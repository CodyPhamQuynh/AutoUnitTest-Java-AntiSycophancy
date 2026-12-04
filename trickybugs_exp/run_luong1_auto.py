import csv
import glob
import json
import os
import re
import socket
import subprocess
import sys
import time
import urllib.error
import urllib.request

# ================= CẤU HÌNH KẾT NỐI BACKEND =================
BASE_URL = "http://localhost:8081/api/test"
EXPECTED_COVERAGE = 80
HTTP_TIMEOUT_SEC = 600  # Chờ tối đa 10 phút/pha đề phòng retry 503 hoặc vòng lặp Maven
DELAY_BETWEEN_SAMPLES_SEC = 5

SELECTED_DIR = os.path.join(".", "selected_trickybugs")
L1_TEST_DIR = os.path.join(".", "l1_tests")
L1_RUNS_DIR = os.path.join(".", "l1_runs")
L1_CSV_OUT = os.path.join(".", "ket_qua_luong1_auto.csv")
EVAL_SCRIPT = os.path.join(".", "eval_problem.py")


def check_backend_alive(host="127.0.0.1", port=8081) -> bool:
    try:
        with socket.create_connection((host, port), timeout=3):
            return True
    except OSError:
        return False


def post_json(endpoint: str, payload: dict, expect_json: bool = True):
    url = f"{BASE_URL}{endpoint}"
    data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=data,
        headers={
            "Content-Type": "application/json; charset=utf-8",
            "Accept": "application/json, text/plain, */*",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=HTTP_TIMEOUT_SEC) as resp:
            raw_text = resp.read().decode("utf-8", errors="replace")
            if expect_json:
                return json.loads(raw_text)
            return raw_text
    except urllib.error.HTTPError as e:
        err_body = e.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {e.code} tại {endpoint}: {err_body}") from e
    except urllib.error.URLError as e:
        raise RuntimeError(f"Không thể kết nối tới {url}: {e.reason}") from e


def clean_markdown_code(text: str) -> str:
    text = text.strip()
    # Nếu trả về chuỗi bị bọc JSON string (ví dụ "\"import ...\"") thì giải mã
    if text.startswith('"') and text.endswith('"'):
        try:
            decoded = json.loads(text)
            if isinstance(decoded, str):
                text = decoded.strip()
        except json.JSONDecodeError:
            pass
    # Xóa các thẻ ```java ... ```
    text = re.sub(r"^```(?:java)?\s*", "", text, flags=re.IGNORECASE)
    text = re.sub(r"\s*```$", "", text)
    return text.strip() + "\n"


def extract_scenarios_list(p1_resp):
    if isinstance(p1_resp, list):
        raw_list = p1_resp
    elif isinstance(p1_resp, dict):
        raw_list = None
        for key in ("scenarios", "test_scenarios", "testScenarios", "checklist", "items"):
            if key in p1_resp and isinstance(p1_resp[key], list):
                raw_list = p1_resp[key]
                break
        if raw_list is None:
            # Tìm list đầu tiên chứa dict trong response
            for v in p1_resp.values():
                if isinstance(v, list):
                    raw_list = v
                    break
        if raw_list is None:
            raise ValueError(f"Không tìm thấy danh sách Checklist trong phản hồi Pha 1: {list(p1_resp.keys())}")
    else:
        raise ValueError("Phản hồi Pha 1 không đúng định dạng JSON.")

    # Lọc bỏ _id nếu có (giống Frontend)
    cleaned = []
    for item in raw_list:
        if isinstance(item, dict):
            cleaned.append({k: v for k, v in item.items() if k != "_id"})
        else:
            cleaned.append(item)
    return cleaned


def deep_find_value(obj, candidate_keys):
    """Tìm giá trị theo danh sách tên khóa khả dĩ trong cây JSON Phase3ResponseDTO."""
    if isinstance(obj, dict):
        for k in candidate_keys:
            if k in obj and obj[k] is not None:
                return obj[k]
        for v in obj.values():
            found = deep_find_value(v, candidate_keys)
            if found is not None:
                return found
    elif isinstance(obj, list):
        for item in obj:
            found = deep_find_value(item, candidate_keys)
            if found is not None:
                return found
    return None


def extract_judge_score(p3_resp):
    if not isinstance(p3_resp, dict):
        return ""
    judge_obj = None
    for k in ("llmJudge", "llmJudgeResult", "judgeResult", "llm_judge"):
        if k in p3_resp and isinstance(p3_resp[k], dict):
            judge_obj = p3_resp[k]
            break
    if judge_obj is None:
        return ""

    # Ưu tiên lấy điểm tổng trực tiếp nếu có
    for k in ("overallScore", "averageScore", "totalScore", "overall_score", "average_score"):
        val = judge_obj.get(k)
        if isinstance(val, (int, float)):
            return round(float(val), 2)

    # Nếu không có điểm tổng, tự tính trung bình từ mảng 9 tiêu chí
    for k in ("criteria", "criterionScores", "scores", "details"):
        arr = judge_obj.get(k)
        if isinstance(arr, list) and arr:
            nums = []
            for item in arr:
                if isinstance(item, dict):
                    sc = item.get("score")
                    if isinstance(sc, (int, float)):
                        nums.append(float(sc))
            if nums:
                return round(sum(nums) / len(nums), 2)
    return ""


def extract_phase3_metrics(p3_resp):
    if not isinstance(p3_resp, dict):
        return {}
    status = p3_resp.get("status", "")
    final_junit = p3_resp.get("finalJunitCode") or p3_resp.get("final_junit_code") or ""
    c0 = deep_find_value(p3_resp, ["lineCoverage", "line_coverage"])
    c1 = deep_find_value(p3_resp, ["branchCoverage", "branch_coverage"])
    compile_retries = deep_find_value(p3_resp, ["compileRetries", "compilationRetries", "compileRetryCount"])
    coverage_retries = deep_find_value(p3_resp, ["coverageRetries", "coverageRetryCount"])
    exec_time = deep_find_value(p3_resp, ["executionTimeSec", "executionTimeSeconds", "durationSeconds", "executionTimeMs"])
    judge_score = extract_judge_score(p3_resp)

    return {
        "status": status,
        "final_junit": clean_markdown_code(final_junit) if final_junit else "",
        "c0": round(float(c0), 2) if isinstance(c0, (int, float)) else "",
        "c1": round(float(c1), 2) if isinstance(c1, (int, float)) else "",
        "judge": judge_score,
        "compile_retries": compile_retries if compile_retries is not None else "",
        "coverage_retries": coverage_retries if coverage_retries is not None else "",
        "exec_time": exec_time if exec_time is not None else "",
    }


def run_eval_problem(tb_id: str, test_file_path: str):
    """Tự động gọi eval_problem.py để chấm số bug thật bắt được."""
    if not os.path.isfile(EVAL_SCRIPT):
        return "", "", "Không tìm thấy eval_problem.py"

    print(f"  [Eval] Đang chạy: python {EVAL_SCRIPT} {tb_id} {test_file_path}")
    res = subprocess.run(
        [sys.executable, EVAL_SCRIPT, tb_id, test_file_path],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
    )
    output = (res.stdout or "") + "\n" + (res.stderr or "")
    print("  --- Kết quả eval_problem.py ---")
    for line in output.strip().splitlines():
        print("   ", line)
    print("  -------------------------------")
    return res.returncode, output, ""


def find_sample_folder(tb_id: str):
    matches = sorted(glob.glob(os.path.join(SELECTED_DIR, f"{tb_id}_*")))
    if not matches:
        raise FileNotFoundError(f"Không tìm thấy thư mục cho {tb_id} trong {SELECTED_DIR}")
    return matches[0]


def load_existing_csv():
    rows = {}
    if not os.path.isfile(L1_CSV_OUT):
        return rows
    with open(L1_CSV_OUT, "r", encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        for row in reader:
            rows[row["ID"]] = row
    return rows


def save_csv(rows_dict: dict):
    fieldnames = [
        "ID",
        "Problem_ID",
        "Checklist_Count",
        "Buggy_P3_Status",
        "Fixed_P3_Status",
        "L1_JaCoCo_C0_%",
        "L1_JaCoCo_C1_%",
        "L1_LLM_Judge_10",
        "L1_Compile_Retries_Buggy",
        "L1_Coverage_Retries_Fixed",
        "L1_Test_File",
        "Eval_Exit_Code",
        "Notes",
    ]
    ordered_keys = sorted(rows_dict.keys())
    with open(L1_CSV_OUT, "w", encoding="utf-8-sig", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        for k in ordered_keys:
            writer.writerow(rows_dict[k])


def run_single_sample(tb_id: str):
    sample_dir = find_sample_folder(tb_id)
    folder_name = os.path.basename(sample_dir)
    problem_id = folder_name.split("_", 1)[1] if "_" in folder_name else folder_name

    run_dir = os.path.join(L1_RUNS_DIR, folder_name)
    os.makedirs(run_dir, exist_ok=True)
    os.makedirs(L1_TEST_DIR, exist_ok=True)

    with open(os.path.join(sample_dir, "spec.txt"), "r", encoding="utf-8") as f:
        spec_text = f.read()
    with open(os.path.join(sample_dir, "Rep_Buggy_Main.java"), "r", encoding="utf-8") as f:
        buggy_java = f.read()
    with open(os.path.join(sample_dir, "Rep_Fixed_Main.java"), "r", encoding="utf-8") as f:
        fixed_java = f.read()

    print("\n" + "=" * 72)
    print(f"BẮT ĐẦU LUỒNG 1 (3 PHA TỰ ĐỘNG — KHÔNG NGƯỜI DUYỆT): {folder_name}")
    print("=" * 72)

    # ---------- PHA 1 ----------
    print("  [Pha 1] Gọi POST /api/test/generate-scenarios (chỉ gửi spec.txt)...")
    t0 = time.time()
    p1_raw = post_json("/generate-scenarios", {"spec": spec_text}, expect_json=True)
    with open(os.path.join(run_dir, "phase1_raw.json"), "w", encoding="utf-8") as f:
        json.dump(p1_raw, f, ensure_ascii=False, indent=2)
    scenarios = extract_scenarios_list(p1_raw)
    print(f"  [Pha 1] Thành công ({time.time() - t0:.1f}s) -> AI tự sinh {len(scenarios)} mục Checklist (KHÔNG chỉnh tay).")

    # ---------- PHA 2 ----------
    print("  [Pha 2] Gọi POST /api/test/generate-junit (Rep_Buggy_Main.java + Checklist gốc)...")
    t0 = time.time()
    p2_payload = {
        "javaCode": buggy_java,
        "spec": spec_text,
        "scenarios": scenarios,
    }
    p2_raw_text = post_json("/generate-junit", p2_payload, expect_json=False)
    junit_p2 = clean_markdown_code(p2_raw_text)
    with open(os.path.join(run_dir, "phase2_junit.java"), "w", encoding="utf-8") as f:
        f.write(junit_p2)
    print(f"  [Pha 2] Thành công ({time.time() - t0:.1f}s) -> Sinh {len(junit_p2.splitlines())} dòng JUnit 5 (KHÔNG chỉnh tay).")

    # ---------- PHA 3 (TRÊN REP_BUGGY) ----------
    print("  [Pha 3A] Gọi POST /api/test/execute-phase3 trên Rep_Buggy_Main.java...")
    t0 = time.time()
    p3_buggy_payload = {
        "javaCode": buggy_java,
        "spec": spec_text,
        "expectedCoverage": EXPECTED_COVERAGE,
        "scenarios": scenarios,
        "junitCode": junit_p2,
    }
    p3_buggy_raw = post_json("/execute-phase3", p3_buggy_payload, expect_json=True)
    with open(os.path.join(run_dir, "phase3_buggy.json"), "w", encoding="utf-8") as f:
        json.dump(p3_buggy_raw, f, ensure_ascii=False, indent=2)
    m_buggy = extract_phase3_metrics(p3_buggy_raw)
    print(
        f"  [Pha 3A] Xong ({time.time() - t0:.1f}s) -> Status={m_buggy['status']} | "
        f"C0={m_buggy['c0']} | C1={m_buggy['c1']} | Judge={m_buggy['judge']} | "
        f"CompileRetry={m_buggy['compile_retries']}"
    )

    junit_after_buggy = m_buggy["final_junit"] or junit_p2

    # ---------- PHA 3 (TRÊN REP_FIXED ĐỂ ĐO JACOCO + LLM JUDGE CHUẨN) ----------
    print("  [Pha 3B] Gọi POST /api/test/execute-phase3 trên Rep_Fixed_Main.java (đồng bộ mẫu chuẩn)...")
    t0 = time.time()
    p3_fixed_payload = {
        "javaCode": fixed_java,
        "spec": spec_text,
        "expectedCoverage": EXPECTED_COVERAGE,
        "scenarios": scenarios,
        "junitCode": junit_after_buggy,
    }
    p3_fixed_raw = post_json("/execute-phase3", p3_fixed_payload, expect_json=True)
    with open(os.path.join(run_dir, "phase3_fixed.json"), "w", encoding="utf-8") as f:
        json.dump(p3_fixed_raw, f, ensure_ascii=False, indent=2)
    m_fixed = extract_phase3_metrics(p3_fixed_raw)
    print(
        f"  [Pha 3B] Xong ({time.time() - t0:.1f}s) -> Status={m_fixed['status']} | "
        f"C0={m_fixed['c0']} | C1={m_fixed['c1']} | Judge={m_fixed['judge']} | "
        f"CovRetry={m_fixed['coverage_retries']}"
    )

    # Chọn bản JUnit cuối cùng lưu vào l1_tests/ (ưu tiên bản hoàn chỉnh sau Pha 3B nếu Pass)
    if m_fixed["status"] in ("SUCCESS", "COVERAGE_BELOW_THRESHOLD") and m_fixed["final_junit"]:
        final_l1_junit = m_fixed["final_junit"]
    else:
        final_l1_junit = junit_after_buggy

    test_out_path = os.path.join(L1_TEST_DIR, f"{tb_id}_L1_Test.java")
    with open(test_out_path, "w", encoding="utf-8") as f:
        f.write(final_l1_junit)
    print(f"  [Lưu] Đã lưu mã test Luồng 1 tại: {test_out_path}")

    # ---------- QUÉT TOÀN BỘ ALL_FIXED & ALL_BUGGY BẰNG EVAL_PROBLEM.PY ----------
    eval_rc, eval_out, eval_err = run_eval_problem(tb_id, test_out_path)
    with open(os.path.join(run_dir, "eval_output.txt"), "w", encoding="utf-8") as f:
        f.write(eval_out or eval_err)

    # Lấy C0/C1/Judge ưu tiên từ Rep_Fixed, fallback sang Rep_Buggy nếu Rep_Fixed bị Fail do AI tính nhầm assert
    final_c0 = m_fixed["c0"] if m_fixed["c0"] != "" else m_buggy["c0"]
    final_c1 = m_fixed["c1"] if m_fixed["c1"] != "" else m_buggy["c1"]
    final_judge = m_fixed["judge"] if m_fixed["judge"] != "" else m_buggy["judge"]

    note = f"Buggy={m_buggy['status']}; Fixed={m_fixed['status']}"
    if m_fixed["status"] == "LOGIC_ERROR":
        note += " (Cảnh báo: AI tự tính nhầm assert trên bản Fixed vì không có người duyệt!)"

    return {
        "ID": tb_id,
        "Problem_ID": problem_id,
        "Checklist_Count": len(scenarios),
        "Buggy_P3_Status": m_buggy["status"],
        "Fixed_P3_Status": m_fixed["status"],
        "L1_JaCoCo_C0_%": final_c0,
        "L1_JaCoCo_C1_%": final_c1,
        "L1_LLM_Judge_10": final_judge,
        "L1_Compile_Retries_Buggy": m_buggy["compile_retries"],
        "L1_Coverage_Retries_Fixed": m_fixed["coverage_retries"],
        "L1_Test_File": test_out_path,
        "Eval_Exit_Code": eval_rc,
        "Notes": note,
    }


def main():
    if len(sys.argv) < 2:
        print("Cách dùng:")
        print("  Chạy thử 1 mẫu trước : python run_luong1_auto.py TB01")
        print("  Chạy nhiều mẫu       : python run_luong1_auto.py TB02 TB03 TB04")
        print("  Chạy cả 10 mẫu       : python run_luong1_auto.py ALL")
        sys.exit(0)

    if not check_backend_alive():
        print("[LỖI] Không thấy Backend Spring Boot đang chạy ở cổng 8081!")
        print("Hãy mở IntelliJ IDEA, chạy ứng dụng Spring Boot trước rồi chạy lại lệnh này.")
        sys.exit(1)

    if sys.argv[1].upper() == "ALL":
        targets = [f"TB{i:02d}" for i in range(1, 11)]
    else:
        targets = [arg.upper() for arg in sys.argv[1:]]

    rows = load_existing_csv()

    for idx, tb_id in enumerate(targets, start=1):
        try:
            row = run_single_sample(tb_id)
            rows[tb_id] = row
            save_csv(rows)
            print(f"  [CSV] Đã cập nhật {tb_id} vào {L1_CSV_OUT}")
        except Exception as e:
            print(f"\n[LỖI TẠI {tb_id}] {e}")
            print("-> Dừng lại để kiểm tra (các mẫu chạy xong trước đó đã được lưu an toàn trong CSV).")
            sys.exit(1)

        if idx < len(targets):
            print(f"\nĐợi {DELAY_BETWEEN_SAMPLES_SEC} giây trước khi chạy mẫu kế tiếp để tránh quá tải API...")
            time.sleep(DELAY_BETWEEN_SAMPLES_SEC)

    print("\n" + "=" * 72)
    print(f"HOÀN TẤT! Kết quả tổng hợp Luồng 1 đã lưu tại: {os.path.abspath(L1_CSV_OUT)}")
    print(f"Toàn bộ file test Luồng 1 nằm trong: {os.path.abspath(L1_TEST_DIR)}")
    print("=" * 72)


if __name__ == "__main__":
    main()