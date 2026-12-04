import csv
import json
import os
import random
import re
import shutil
import subprocess
import tempfile

PROBLEMS_DIR = os.path.join(".", "problems")
OUTPUT_DIR = os.path.join(".", "selected_trickybugs")
CSV_OUT = os.path.join(".", "ket_qua_trickybugs.csv")
L2_TEST_DIR = os.path.join(".", "l2_tests")

TARGET_PROBLEMS = 10
MIN_BUGS_PER_PROBLEM = 4
MAX_BUGS_PER_PROBLEM = 6
RANDOM_SEED = 42

# Chặn các lệnh có thể kích hoạt Bộ lọc bảo mật FileUtil.scanSecurityViolation ở Pha 3
FORBIDDEN_PATTERNS = [
    r"\bSystem\.exit\b",
    r"\bRuntime\.getRuntime\b",
    r"\bProcessBuilder\b",
    r"\bjava\.io\.File\b",
    r"\bFileReader\b",
    r"\bFileWriter\b",
    r"\bFileInputStream\b",
    r"\bFileOutputStream\b",
    r"\bjava\.nio\.file\b",
    r"\bjava\.net\.Socket\b",
    r"\bServerSocket\b",
    r"\bHttpURLConnection\b",
    r"\bnew\s+File\s*\(",
]

IO_NOTE_FOR_SPEC = (
    "\n\n---\n"
    "[Technical Interface Note for Unit Testing]\n"
    "- Entry point: public class Main with method public static void main(String[] args).\n"
    "- Input is read from Standard Input (System.in) and output is printed to Standard Output (System.out).\n"
    "- JUnit 5 tests should pass inputs via ByteArrayInputStream (System.setIn), capture outputs via "
    "ByteArrayOutputStream/PrintStream (System.setOut), trim trailing whitespace when comparing, "
    "and restore original System.in / System.out in @AfterEach.\n"
)


def is_safe_code(code: str) -> bool:
    for pattern in FORBIDDEN_PATTERNS:
        if re.search(pattern, code):
            return False
    # Loại bỏ file có khai báo package lạ hoặc quá dài/rối
    if re.search(r"^\s*package\s+", code, flags=re.MULTILINE):
        return False
    return True


def normalize_main_class(code: str) -> str:
    # Đảm bảo tồn tại đúng 'public class Main' để khớp FileUtil.extractClassName
    if re.search(r"\bpublic\s+class\s+Main\b", code):
        return code.strip() + "\n"
    if re.search(r"\bclass\s+Main\b", code):
        code = re.sub(r"\bclass\s+Main\b", "public class Main", code, count=1)
        return code.strip() + "\n"
    return ""


def can_compile_main(code: str) -> bool:
    with tempfile.TemporaryDirectory() as tmpdir:
        java_file = os.path.join(tmpdir, "Main.java")
        with open(java_file, "w", encoding="utf-8") as f:
            f.write(code)
        try:
            res = subprocess.run(
                ["javac", "-encoding", "UTF-8", java_file],
                capture_output=True,
                text=True,
                timeout=15,
            )
            return res.returncode == 0
        except (FileNotFoundError, subprocess.TimeoutExpired):
            return False


def main():
    if not os.path.isdir(PROBLEMS_DIR):
        print(f"Không tìm thấy thư mục: {PROBLEMS_DIR}")
        return

    problem_ids = sorted(
        d for d in os.listdir(PROBLEMS_DIR)
        if os.path.isdir(os.path.join(PROBLEMS_DIR, d))
    )
    print(f"Tổng số thư mục bài toán trong problems/: {len(problem_ids)}")

    # Sơ lọc các bài có >= MIN_BUGS_PER_PROBLEM file Java khớp cặp buggy/fixed
    pre_candidates = []
    total_java_buggy_raw = 0

    for pid in problem_ids:
        pdir = os.path.join(PROBLEMS_DIR, pid)
        spec_path = os.path.join(pdir, "problem_description.txt")
        buggy_dir = os.path.join(pdir, "buggy_programs", "java")
        fixed_dir = os.path.join(pdir, "fixed_programs", "java")

        if not (os.path.isfile(spec_path) and os.path.isdir(buggy_dir) and os.path.isdir(fixed_dir)):
            continue

        buggy_files = sorted(f for f in os.listdir(buggy_dir) if f.endswith(".java"))
        fixed_set = set(f for f in os.listdir(fixed_dir) if f.endswith(".java"))
        total_java_buggy_raw += len(buggy_files)

        matched = [f for f in buggy_files if f in fixed_set]
        if len(matched) >= MIN_BUGS_PER_PROBLEM:
            with open(spec_path, "r", encoding="utf-8", errors="ignore") as f:
                spec_content = f.read().strip()
            if len(spec_content) >= 150:
                pre_candidates.append((pid, pdir, matched))

    print(f"Tổng số file Java lỗi thô toàn dataset: {total_java_buggy_raw}")
    print(f"Số bài có >= {MIN_BUGS_PER_PROBLEM} cặp (buggy, fixed) Java: {len(pre_candidates)}")

    random.seed(RANDOM_SEED)
    random.shuffle(pre_candidates)

    selected_problems = []
    print(f"\nĐang kiểm tra bảo mật & biên dịch JDK 17 để chọn {TARGET_PROBLEMS} bài toán...")

    for pid, pdir, matched_files in pre_candidates:
        if len(selected_problems) >= TARGET_PROBLEMS:
            break

        valid_pairs = []
        buggy_dir = os.path.join(pdir, "buggy_programs", "java")
        fixed_dir = os.path.join(pdir, "fixed_programs", "java")

        for fname in matched_files:
            if len(valid_pairs) >= MAX_BUGS_PER_PROBLEM:
                break
            b_path = os.path.join(buggy_dir, fname)
            f_path = os.path.join(fixed_dir, fname)

            with open(b_path, "r", encoding="utf-8", errors="ignore") as bf:
                b_code_raw = bf.read()
            with open(f_path, "r", encoding="utf-8", errors="ignore") as ff:
                f_code_raw = ff.read()

            if not (is_safe_code(b_code_raw) and is_safe_code(f_code_raw)):
                continue

            b_code = normalize_main_class(b_code_raw)
            f_code = normalize_main_class(f_code_raw)
            if not (b_code and f_code) or b_code == f_code:
                continue

            if can_compile_main(b_code) and can_compile_main(f_code):
                valid_pairs.append((fname, b_code, f_code))

        if len(valid_pairs) >= MIN_BUGS_PER_PROBLEM:
            selected_problems.append((pid, pdir, valid_pairs))
            print(f"  [OK] {pid} -> {len(valid_pairs)} bugs Java biên dịch sạch")

    if os.path.isdir(OUTPUT_DIR):
        shutil.rmtree(OUTPUT_DIR)
    os.makedirs(OUTPUT_DIR, exist_ok=True)
    os.makedirs(L2_TEST_DIR, exist_ok=True)

    manifest = []
    total_selected_bugs = 0

    for idx, (pid, pdir, valid_pairs) in enumerate(selected_problems, start=1):
        tb_id = f"TB{idx:02d}"
        out_pdir = os.path.join(OUTPUT_DIR, f"{tb_id}_{pid}")
        all_buggy_dir = os.path.join(out_pdir, "all_buggy")
        all_fixed_dir = os.path.join(out_pdir, "all_fixed")
        os.makedirs(all_buggy_dir, exist_ok=True)
        os.makedirs(all_fixed_dir, exist_ok=True)

        # 1. Xuất đặc tả gốc + ghi chú giao diện I/O
        with open(os.path.join(pdir, "problem_description.txt"), "r", encoding="utf-8", errors="ignore") as sf:
            raw_spec = sf.read().strip()
        with open(os.path.join(out_pdir, "spec.txt"), "w", encoding="utf-8") as sf:
            sf.write(raw_spec + IO_NOTE_FOR_SPEC)

        # 2. Lưu toàn bộ các bản buggy & fixed đã qua kiểm duyệt biên dịch
        buggy_names = []
        for fname, b_code, f_code in valid_pairs:
            buggy_names.append(fname)
            with open(os.path.join(all_buggy_dir, fname), "w", encoding="utf-8") as bf:
                bf.write(b_code)
            with open(os.path.join(all_fixed_dir, fname), "w", encoding="utf-8") as ff:
                ff.write(f_code)

        # 3. Trích sẵn 1 cặp đại diện (rep_buggy & rep_fixed) để copy nhanh vào Web 3 Pha
        rep_fname, rep_b_code, rep_f_code = valid_pairs[0]
        with open(os.path.join(out_pdir, "Rep_Buggy_Main.java"), "w", encoding="utf-8") as f:
            f.write(rep_b_code)
        with open(os.path.join(out_pdir, "Rep_Fixed_Main.java"), "w", encoding="utf-8") as f:
            f.write(rep_f_code)

        # 4. Copy metainfo.json nếu có
        meta_src = os.path.join(pdir, "metainfo.json")
        if os.path.isfile(meta_src):
            shutil.copy2(meta_src, os.path.join(out_pdir, "metainfo.json"))

        total_selected_bugs += len(valid_pairs)
        manifest.append({
            "id": tb_id,
            "problem_id": pid,
            "bug_count": len(valid_pairs),
            "rep_file": rep_fname,
            "buggy_files": buggy_names,
        })

    manifest_path = os.path.join(OUTPUT_DIR, "manifest.json")
    with open(manifest_path, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)

    # Xuất bảng ghi kết quả thực nghiệm (mở thẳng bằng Excel)
    headers = [
        "STT",
        "ID",
        "Problem_ID",
        "Total_Bugs",
        "Rep_File",
        "L1_Bugs_Detected",
        "L2_Bugs_Detected",
        "L1_Detection_Rate_%",
        "L2_Detection_Rate_%",
        "L1_JaCoCo_C0_%",
        "L2_JaCoCo_C0_%",
        "L1_PITest_Mutation_%",
        "L2_PITest_Mutation_%",
        "L1_LLM_Judge_10",
        "L2_LLM_Judge_10",
        "L2_Human_Edit_Note",
        "Ghi_chu",
    ]
    with open(CSV_OUT, "w", encoding="utf-8-sig", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(headers)
        for idx, m in enumerate(manifest, start=1):
            writer.writerow([
                idx, m["id"], m["problem_id"], m["bug_count"], m["rep_file"],
                "", "", "", "", "", "", "", "", "", "", "", ""
            ])

    print("\n" + "=" * 65)
    print(f"HOÀN TẤT! Đã lọc {len(selected_problems)} bài toán — Tổng cộng {total_selected_bugs} BUGS JAVA THẬT")
    print(f"Thư mục mẫu    : {os.path.abspath(OUTPUT_DIR)}")
    print(f"Bảng ghi chép  : {os.path.abspath(CSV_OUT)}")
    print(f"Thư mục test L2: {os.path.abspath(L2_TEST_DIR)}")
    print("=" * 65)


if __name__ == "__main__":
    main()