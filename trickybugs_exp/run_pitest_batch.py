import csv
import glob
import os
import re
import shutil
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

SELECTED_DIR = os.path.join(".", "selected_trickybugs")
L1_TEST_DIR = os.path.join(".", "l1_tests")
L2_TEST_DIR = os.path.join(".", "l2_tests")

WORKSPACE_DIR = os.path.join(".", "pitest_workspace")
REPORTS_ROOT = os.path.join(".", "pitest_reports")
CSV_OUT = os.path.join(".", "ket_qua_pitest.csv")

PACKAGE_NAME = "com.benchmark"
MAVEN_TIMEOUT_SEC = 240  # Tối đa 4 phút/lượt chạy PITest

POM_XML_CONTENT = """<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.benchmark</groupId>
    <artifactId>trickybugs-pitest-benchmark</artifactId>
    <version>1.0.0</version>

    <properties>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <version>5.10.2</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.mockito</groupId>
            <artifactId>mockito-core</artifactId>
            <version>5.11.0</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.mockito</groupId>
            <artifactId>mockito-junit-jupiter</artifactId>
            <version>5.11.0</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.2.5</version>
            </plugin>
            <plugin>
                <groupId>org.pitest</groupId>
                <artifactId>pitest-maven</artifactId>
                <version>1.15.2</version>
                <dependencies>
                    <dependency>
                        <groupId>org.pitest</groupId>
                        <artifactId>pitest-junit5-plugin</artifactId>
                        <version>1.2.1</version>
                    </dependency>
                </dependencies>
                <configuration>
                    <timestampedReports>false</timestampedReports>
                    <threads>4</threads>
                    <timeoutConstant>8000</timeoutConstant>
                    <outputFormats>
                        <outputFormat>XML</outputFormat>
                        <outputFormat>HTML</outputFormat>
                    </outputFormats>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
"""


def find_mvn_executable() -> str:
    for candidate in ("mvn.cmd", "mvn"):
        found = shutil.which(candidate)
        if found:
            return found
    # Fallback theo đường dẫn cài đặt chuẩn
    default_win = r"C:\maven\apache-maven-3.9.16\bin\mvn.cmd"
    if os.path.isfile(default_win):
        return default_win
    raise FileNotFoundError("Không tìm thấy lệnh mvn/mvn.cmd trong PATH hoặc C:\\maven\\apache-maven-3.9.16\\bin.")


def strip_comments(java_code: str) -> str:
    no_block = re.sub(r"/\*.*?\*/", "", java_code, flags=re.DOTALL)
    no_line = re.sub(r"//.*?$", "", no_block, flags=re.MULTILINE)
    return no_line


def extract_class_name(java_code: str, fallback: str) -> str:
    clean = strip_comments(java_code)
    m = re.search(r"\bpublic\s+class\s+([A-Za-z_]\w*)", clean)
    if m:
        return m.group(1)
    m = re.search(r"\bclass\s+([A-Za-z_]\w*)", clean)
    if m:
        return m.group(1)
    return fallback


def normalize_package(java_code: str, package_name: str) -> str:
    # Xóa BOM hoặc markdown fence nếu còn sót
    code = java_code.lstrip("\ufeff").strip()
    code = re.sub(r"^```(?:java)?\s*", "", code, flags=re.IGNORECASE)
    code = re.sub(r"\s*```$", "", code).strip()
    # Xóa khai báo package cũ (nếu có) và chèn package com.benchmark;
    code = re.sub(r"^\s*package\s+[^;]+;\s*", "", code, count=1, flags=re.MULTILINE)
    return f"package {package_name};\n\n{code}\n"


def init_workspace():
    os.makedirs(WORKSPACE_DIR, exist_ok=True)
    pom_path = os.path.join(WORKSPACE_DIR, "pom.xml")
    with open(pom_path, "w", encoding="utf-8") as f:
        f.write(POM_XML_CONTENT)


def prepare_sources(fixed_main_path: str, test_file_path: str) -> str:
    main_pkg_dir = os.path.join(WORKSPACE_DIR, "src", "main", "java", *PACKAGE_NAME.split("."))
    test_pkg_dir = os.path.join(WORKSPACE_DIR, "src", "test", "java", *PACKAGE_NAME.split("."))

    src_root = os.path.join(WORKSPACE_DIR, "src")
    if os.path.isdir(src_root):
        shutil.rmtree(src_root)
    os.makedirs(main_pkg_dir, exist_ok=True)
    os.makedirs(test_pkg_dir, exist_ok=True)

    with open(fixed_main_path, "r", encoding="utf-8", errors="replace") as f:
        main_code = normalize_package(f.read(), PACKAGE_NAME)
    with open(os.path.join(main_pkg_dir, "Main.java"), "w", encoding="utf-8") as f:
        f.write(main_code)

    with open(test_file_path, "r", encoding="utf-8", errors="replace") as f:
        raw_test = f.read()
    test_class_name = extract_class_name(raw_test, fallback="MainTest")
    test_code = normalize_package(raw_test, PACKAGE_NAME)
    with open(os.path.join(test_pkg_dir, f"{test_class_name}.java"), "w", encoding="utf-8") as f:
        f.write(test_code)

    return test_class_name


def parse_mutations_xml(report_dir: str):
    xml_candidates = glob.glob(os.path.join(report_dir, "**", "mutations.xml"), recursive=True)
    if not xml_candidates:
        return None
    xml_path = xml_candidates[0]
    tree = ET.parse(xml_path)
    root = tree.getroot()

    total = 0
    detected = 0
    killed = 0
    timed_out = 0
    survived = 0
    no_coverage = 0

    for mut in root.findall("mutation"):
        total += 1
        is_det = str(mut.attrib.get("detected", "false")).lower() == "true"
        status = str(mut.attrib.get("status", "")).upper()
        if is_det:
            detected += 1
        if status == "KILLED":
            killed += 1
        elif status == "TIMED_OUT":
            timed_out += 1
        elif status == "SURVIVED":
            survived += 1
        elif status == "NO_COVERAGE":
            no_coverage += 1

    score = round((detected / total * 100.0), 2) if total > 0 else 0.0
    return {
        "total": total,
        "detected": detected,
        "killed": killed,
        "timed_out": timed_out,
        "survived": survived,
        "no_coverage": no_coverage,
        "score": score,
    }


def run_single_pitest(mvn_exe: str, tb_id: str, flow_label: str, fixed_main_path: str, test_file_path: str):
    if not os.path.isfile(test_file_path):
        return {
            "status": "MISSING_TEST_FILE",
            "score": "",
            "detected": 0,
            "total": 0,
            "detail": f"Không thấy file {test_file_path}",
        }

    test_class_name = prepare_sources(fixed_main_path, test_file_path)
    report_dir = os.path.abspath(os.path.join(REPORTS_ROOT, tb_id, flow_label))
    if os.path.isdir(report_dir):
        shutil.rmtree(report_dir)
    os.makedirs(report_dir, exist_ok=True)

    cmd = [
        mvn_exe,
        "-B",
        "clean",
        "test-compile",
        "org.pitest:pitest-maven:mutationCoverage",
        f"-DreportsDirectory={report_dir}",
        f"-DtargetClasses={PACKAGE_NAME}.*",
        f"-DexcludedClasses={PACKAGE_NAME}.{test_class_name}",
        f"-DtargetTests={PACKAGE_NAME}.{test_class_name}",
    ]

    t0 = time.time()
    try:
        res = subprocess.run(
            cmd,
            cwd=WORKSPACE_DIR,
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=MAVEN_TIMEOUT_SEC,
        )
    except subprocess.TimeoutExpired:
        return {
            "status": "TIMEOUT",
            "score": "",
            "detected": 0,
            "total": 0,
            "detail": f"Quá thời gian chờ {MAVEN_TIMEOUT_SEC}s",
        }

    elapsed = time.time() - t0
    full_log = (res.stdout or "") + "\n" + (res.stderr or "")
    with open(os.path.join(report_dir, "maven_pitest.log"), "w", encoding="utf-8") as lf:
        lf.write(full_log)

    stats = parse_mutations_xml(report_dir)
    if res.returncode == 0 and stats is not None:
        detail = (
            f"{stats['detected']}/{stats['total']} "
            f"(KILLED={stats['killed']}, TIMEOUT={stats['timed_out']}, "
            f"SURVIVED={stats['survived']}, NO_COV={stats['no_coverage']}, {elapsed:.1f}s)"
        )
        return {
            "status": "OK",
            "score": stats["score"],
            "detected": stats["detected"],
            "total": stats["total"],
            "detail": detail,
        }

    # Nhận diện nguyên nhân lỗi chuẩn xác
    if "All tests did not pass without mutation" in full_log or "did not pass without mutation" in full_log:
        return {
            "status": "INVALID_FAIL_FIXED",
            "score": 0.0,
            "detected": 0,
            "total": 0,
            "detail": f"Bộ test bị Fail trên Rep_Fixed_Main.java (False Positive) ({elapsed:.1f}s)",
        }
    if "COMPILATION ERROR" in full_log:
        return {
            "status": "COMPILE_ERROR",
            "score": 0.0,
            "detected": 0,
            "total": 0,
            "detail": f"Lỗi biên dịch khi chạy PITest ({elapsed:.1f}s) — xem maven_pitest.log",
        }

    tail = " | ".join(line.strip() for line in full_log.strip().splitlines()[-5:])
    return {
        "status": "ERROR",
        "score": "",
        "detected": 0,
        "total": 0,
        "detail": f"Exit={res.returncode} ({elapsed:.1f}s): {tail[:180]}",
    }


def find_sample_folder(tb_id: str) -> str:
    matches = sorted(glob.glob(os.path.join(SELECTED_DIR, f"{tb_id}_*")))
    if not matches:
        raise FileNotFoundError(f"Không tìm thấy thư mục mẫu cho {tb_id} trong {SELECTED_DIR}")
    return matches[0]


def load_existing_csv():
    rows = {}
    if not os.path.isfile(CSV_OUT):
        return rows
    with open(CSV_OUT, "r", encoding="utf-8-sig", newline="") as f:
        for r in csv.DictReader(f):
            rows[r["ID"]] = r
    return rows


def save_csv(rows_dict: dict):
    fieldnames = [
        "ID",
        "Problem_ID",
        "L1_PITest_Status",
        "L1_PITest_Mutation_%",
        "L1_Mutants_Detected_Total",
        "L2_PITest_Status",
        "L2_PITest_Mutation_%",
        "L2_Mutants_Detected_Total",
        "L1_Detail",
        "L2_Detail",
    ]
    with open(CSV_OUT, "w", encoding="utf-8-sig", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        for k in sorted(rows_dict.keys()):
            writer.writerow(rows_dict[k])


def main():
    if len(sys.argv) < 2:
        print("Cách dùng:")
        print("  Chạy thử 1 mẫu trước : python run_pitest_batch.py TB01")
        print("  Chạy cả 10 mẫu       : python run_pitest_batch.py ALL")
        sys.exit(0)

    mvn_exe = find_mvn_executable()
    init_workspace()

    if sys.argv[1].upper() == "ALL":
        targets = [f"TB{i:02d}" for i in range(1, 11)]
    else:
        targets = [arg.upper() for arg in sys.argv[1:]]

    rows = load_existing_csv()

    print(f"Maven thực thi : {mvn_exe}")
    print(f"Workspace tạm  : {os.path.abspath(WORKSPACE_DIR)}")
    print(f"Thư mục báo cáo: {os.path.abspath(REPORTS_ROOT)}")

    for tb_id in targets:
        sample_dir = find_sample_folder(tb_id)
        folder_name = os.path.basename(sample_dir)
        problem_id = folder_name.split("_", 1)[1] if "_" in folder_name else folder_name
        fixed_main = os.path.join(sample_dir, "Rep_Fixed_Main.java")

        l1_test = os.path.join(L1_TEST_DIR, f"{tb_id}_L1_Test.java")
        l2_test = os.path.join(L2_TEST_DIR, f"{tb_id}_L2_Test.java")

        print("\n" + "=" * 72)
        print(f"ĐANG ĐO PITEST MUTATION SCORE: {folder_name}")
        print("=" * 72)

        print(f"  [Luồng 1] Đang chạy PITest trên {l1_test}...")
        r1 = run_single_pitest(mvn_exe, tb_id, "luong1", fixed_main, l1_test)
        print(f"  [Luồng 1] -> {r1['status']} | Score = {r1['score']}% | {r1['detail']}")

        print(f"  [Luồng 2] Đang chạy PITest trên {l2_test}...")
        r2 = run_single_pitest(mvn_exe, tb_id, "luong2", fixed_main, l2_test)
        print(f"  [Luồng 2] -> {r2['status']} | Score = {r2['score']}% | {r2['detail']}")

        rows[tb_id] = {
            "ID": tb_id,
            "Problem_ID": problem_id,
            "L1_PITest_Status": r1["status"],
            "L1_PITest_Mutation_%": r1["score"],
            "L1_Mutants_Detected_Total": f"'{r1['detected']}/{r1['total']}" if r1["total"] > 0 else "0/0",
            "L2_PITest_Status": r2["status"],
            "L2_PITest_Mutation_%": r2["score"],
            "L2_Mutants_Detected_Total": f"'{r2['detected']}/{r2['total']}" if r2["total"] > 0 else "0/0",
            "L1_Detail": r1["detail"],
            "L2_Detail": r2["detail"],
        }
        save_csv(rows)

    print("\n" + "=" * 72)
    print(f"HOÀN TẤT! Bảng kết quả PITest đã lưu tại: {os.path.abspath(CSV_OUT)}")
    print("=" * 72)


if __name__ == "__main__":
    main()