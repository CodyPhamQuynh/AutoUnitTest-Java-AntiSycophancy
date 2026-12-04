import csv
import glob
import os
import re

L1_CSV_IN = os.path.join(".", "ket_qua_luong1_auto.csv")
L1_RUNS_DIR = os.path.join(".", "l1_runs")
L1_FULL_CSV_OUT = os.path.join(".", "tong_hop_luong1_day_du.csv")


def parse_eval_output(tb_id: str):
    matches = sorted(glob.glob(os.path.join(L1_RUNS_DIR, f"{tb_id}_*", "eval_output.txt")))
    if not matches:
        return "", "", "", "", "Không tìm thấy eval_output.txt"

    with open(matches[0], "r", encoding="utf-8", errors="replace") as f:
        text = f.read()

    # Tìm dòng: Ban fixed PASS 100% : X/Y
    m_fixed = re.search(r"Ban fixed PASS 100%\s*:\s*(\d+)\s*/\s*(\d+)", text, flags=re.IGNORECASE)
    # Tìm dòng: Bat duoc bug THAT (True+) : X/Y bugs (Z%)
    m_caught = re.search(
        r"Bat duoc bug THAT.*?:\s*(\d+)\s*/\s*(\d+)\s*bugs?\s*\(([\d.]+)%\)",
        text,
        flags=re.IGNORECASE,
    )

    fixed_str = f"{m_fixed.group(1)}/{m_fixed.group(2)}" if m_fixed else ""
    if m_caught:
        caught_num = int(m_caught.group(1))
        total_num = int(m_caught.group(2))
        rate_pct = float(m_caught.group(3))
        caught_str = f"'{caught_num}/{total_num}"
        return fixed_str, caught_str, total_num, rate_pct, ""

    # Dự phòng nếu định dạng log khác
    tail = " | ".join(line.strip() for line in text.strip().splitlines()[-4:])
    return fixed_str, "", "", "", f"Cần kiểm tra tay: {tail}"


def main():
    if not os.path.isfile(L1_CSV_IN):
        print(f"Không tìm thấy file {L1_CSV_IN}")
        return

    with open(L1_CSV_IN, "r", encoding="utf-8-sig", newline="") as f:
        rows = list(csv.DictReader(f))

    total_bugs_all = 0
    total_caught_all = 0
    out_rows = []

    print(f"{'ID':<6} {'Fixed_PASS':<12} {'L1_Caught':<12} {'Rate(%)':<10} {'Fixed_P3':<14} {'C0(%)':<8} {'Judge'}")
    print("-" * 76)

    for r in rows:
        tb_id = r["ID"]
        fixed_pass, caught_str, total_num, rate_pct, warn = parse_eval_output(tb_id)

        if isinstance(total_num, int) and caught_str:
            caught_num = int(caught_str.lstrip("'").split("/")[0])
            total_bugs_all += total_num
            total_caught_all += caught_num

        print(
            f"{tb_id:<6} {fixed_pass:<12} {caught_str.lstrip(chr(39)):<12} "
            f"{str(rate_pct):<10} {r['Fixed_P3_Status']:<14} {r['L1_JaCoCo_C0_%']:<8} {r['L1_LLM_Judge_10']}"
        )
        if warn:
            print(f"   -> [Ghi chú] {warn}")

        new_row = dict(r)
        new_row["L1_Fixed_Pass_Eval"] = f"'{fixed_pass}" if fixed_pass else ""
        new_row["L1_Bugs_Detected"] = caught_str
        new_row["L1_Detection_Rate_%"] = rate_pct
        out_rows.append(new_row)

    fieldnames = [
        "ID",
        "Problem_ID",
        "Checklist_Count",
        "Buggy_P3_Status",
        "Fixed_P3_Status",
        "L1_Fixed_Pass_Eval",
        "L1_Bugs_Detected",
        "L1_Detection_Rate_%",
        "L1_JaCoCo_C0_%",
        "L1_JaCoCo_C1_%",
        "L1_LLM_Judge_10",
        "L1_Compile_Retries_Buggy",
        "L1_Coverage_Retries_Fixed",
        "L1_Test_File",
        "Eval_Exit_Code",
        "Notes",
    ]

    with open(L1_FULL_CSV_OUT, "w", encoding="utf-8-sig", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(out_rows)

    print("-" * 76)
    if total_bugs_all > 0:
        print(
            f"TỔNG HỢP LUỒNG 1: Bắt được {total_caught_all}/{total_bugs_all} bugs thật "
            f"({total_caught_all / total_bugs_all * 100:.2f}%)"
        )
    print(f"Đã xuất file đầy đủ tại: {os.path.abspath(L1_FULL_CSV_OUT)}")


if __name__ == "__main__":
    main()