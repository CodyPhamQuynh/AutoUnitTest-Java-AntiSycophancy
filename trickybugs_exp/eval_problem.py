import os
import re
import subprocess
import sys
import tempfile

CP_CACHE_FILE = os.path.abspath(os.path.join(".", ".eval_cp.txt"))

POM_XML = """<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.eval</groupId>
    <artifactId>trickybugs-eval</artifactId>
    <version>1.0</version>
    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>
    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <version>5.10.2</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.junit.platform</groupId>
            <artifactId>junit-platform-launcher</artifactId>
            <version>1.10.2</version>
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
</project>
"""

RUNNER_JAVA = """import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;

import java.io.PrintStream;

public class IsolatedJUnitRunner {
    public static void main(String[] args) {
        PrintStream realOut = System.out;
        if (args.length < 2) {
            realOut.println("USAGE_ERROR");
            System.exit(2);
        }
        String mode = args[0];
        Launcher launcher = LauncherFactory.create();

        if ("--list".equals(mode)) {
            String className = args[1];
            LauncherDiscoveryRequest req = LauncherDiscoveryRequestBuilder.request()
                    .selectors(DiscoverySelectors.selectClass(className))
                    .build();
            TestPlan plan = launcher.discover(req);
            for (TestIdentifier root : plan.getRoots()) {
                for (TestIdentifier id : plan.getDescendants(root)) {
                    if (id.isTest()) {
                        realOut.println("TEST_UID:" + id.getUniqueId());
                    }
                }
            }
            return;
        }

        if ("--run".equals(mode)) {
            String uniqueId = args[1];
            LauncherDiscoveryRequest req = LauncherDiscoveryRequestBuilder.request()
                    .selectors(DiscoverySelectors.selectUniqueId(uniqueId))
                    .build();
            final String[] outcome = {"NO_TEST"};
            launcher.registerTestExecutionListeners(new TestExecutionListener() {
                @Override
                public void executionFinished(TestIdentifier id, TestExecutionResult result) {
                    if (id.isTest()) {
                        if (result.getStatus() == TestExecutionResult.Status.SUCCESSFUL) {
                            outcome[0] = "PASS";
                        } else {
                            Throwable t = result.getThrowable().orElse(null);
                            if (t instanceof AssertionError) {
                                outcome[0] = "FAIL";
                            } else {
                                outcome[0] = "ERR";
                            }
                        }
                    }
                }
            });
            launcher.execute(req);
            realOut.println("TEST_RESULT:" + outcome[0]);
        }
    }
}
"""


def strip_package(code: str) -> str:
    return re.sub(r"^\s*package\s+[\w.]+;\s*", "", code, flags=re.MULTILINE)


def extract_class_name(code: str, fallback: str = "MainTest") -> str:
    clean = re.sub(r"//.*?$|/\*.*?\*/", "", code, flags=re.MULTILINE | re.DOTALL)
    m = re.search(r"\b(?:public\s+)?class\s+([A-Za-z_][A-Za-z0-9_]*)", clean)
    return m.group(1) if m else fallback


def ensure_classpath() -> str:
    if os.path.isfile(CP_CACHE_FILE):
        with open(CP_CACHE_FILE, "r", encoding="utf-8") as f:
            cp = f.read().strip()
        if cp:
            first_jar = cp.split(os.pathsep)[0]
            if os.path.isfile(first_jar):
                return cp

    print("Dang tai va luu cache classpath JUnit 5 (chi chay 1 lan duy nhat)...")
    with tempfile.TemporaryDirectory() as tmp:
        with open(os.path.join(tmp, "pom.xml"), "w", encoding="utf-8") as f:
            f.write(POM_XML)
        res = subprocess.run(
            [
                "cmd.exe", "/c", "mvn.cmd",
                "dependency:build-classpath",
                "-DincludeScope=test",
                f"-Dmdep.outputFile={CP_CACHE_FILE}",
                "-B",
            ],
            cwd=tmp,
            capture_output=True,
            text=True,
            timeout=120,
        )
        if res.returncode != 0 or not os.path.isfile(CP_CACHE_FILE):
            print("Loi xay dung classpath Maven:\n", res.stdout[-1500:], res.stderr[-1000:])
            sys.exit(1)

    with open(CP_CACHE_FILE, "r", encoding="utf-8") as f:
        return f.read().strip()


def run_isolated(main_code: str, test_code: str, test_class_name: str, dep_cp: str):
    """Bien dich 1 lan, sau do chay TUNG ham @Test trong 1 JVM moi (chong ro ri bien static)."""
    with tempfile.TemporaryDirectory() as tmp:
        main_java = os.path.join(tmp, "Main.java")
        test_java = os.path.join(tmp, f"{test_class_name}.java")
        runner_java = os.path.join(tmp, "IsolatedJUnitRunner.java")
        classes_dir = os.path.join(tmp, "classes")
        os.makedirs(classes_dir, exist_ok=True)

        with open(main_java, "w", encoding="utf-8") as f:
            f.write(strip_package(main_code))
        with open(test_java, "w", encoding="utf-8") as f:
            f.write(strip_package(test_code))
        with open(runner_java, "w", encoding="utf-8") as f:
            f.write(RUNNER_JAVA)

        comp = subprocess.run(
            [
                "javac", "-encoding", "UTF-8",
                "-cp", dep_cp,
                "-d", classes_dir,
                main_java, test_java, runner_java,
            ],
            capture_output=True,
            text=True,
            timeout=30,
        )
        if comp.returncode != 0:
            return "COMPILE_ERROR", 0, 0, 0, 0

        full_cp = classes_dir + os.pathsep + dep_cp

        # Lay danh sach toan bo test method uniqueId
        lst = subprocess.run(
            ["java", "-cp", full_cp, "IsolatedJUnitRunner", "--list", test_class_name],
            capture_output=True,
            text=True,
            timeout=20,
        )
        uids = [
            line[len("TEST_UID:"):].strip()
            for line in lst.stdout.splitlines()
            if line.startswith("TEST_UID:")
        ]
        if not uids:
            return "NO_TESTS", 0, 0, 0, 0

        passed = failed = errored = timeouts = 0
        for uid in uids:
            try:
                r = subprocess.run(
                    ["java", "-cp", full_cp, "IsolatedJUnitRunner", "--run", uid],
                    capture_output=True,
                    text=True,
                    timeout=8,
                )
                result_tag = "ERR"
                for line in reversed(r.stdout.splitlines()):
                    if line.startswith("TEST_RESULT:"):
                        result_tag = line[len("TEST_RESULT:"):].strip()
                        break
                if result_tag == "PASS":
                    passed += 1
                elif result_tag == "FAIL":
                    failed += 1
                else:
                    errored += 1
            except subprocess.TimeoutExpired:
                timeouts += 1

        total = len(uids)
        if timeouts > 0 and failed == 0 and errored == 0:
            return "TIMEOUT", total, failed, errored, timeouts
        if failed > 0 or errored > 0 or timeouts > 0:
            return "FAIL", total, failed, errored, timeouts
        return "PASS", total, 0, 0, 0


def main():
    if len(sys.argv) < 3:
        print("Cach dung: python eval_problem.py <TB_ID> <duong_dan_file_test>")
        print("Vi du    : python eval_problem.py TB04 l2_tests/TB04_L2_Test.java")
        return

    tb_id = sys.argv[1].upper()
    test_path = sys.argv[2]

    base = os.path.join(".", "selected_trickybugs")
    matches = [d for d in os.listdir(base) if d.upper().startswith(tb_id + "_")]
    if not matches:
        print(f"Khong tim thay thu muc cho {tb_id} trong {base}")
        return

    pdir = os.path.join(base, matches[0])
    with open(test_path, "r", encoding="utf-8") as f:
        test_code = f.read()
    test_class_name = extract_class_name(test_code)
    dep_cp = ensure_classpath()

    print(f"=== DANH GIA CO LAP TUNG TEST: {matches[0]} | {test_path} ({test_class_name}) ===\n")

    fixed_dir = os.path.join(pdir, "all_fixed")
    buggy_dir = os.path.join(pdir, "all_buggy")
    files = sorted(f for f in os.listdir(buggy_dir) if f.endswith(".java"))

    valid_fixed = 0
    true_caught = 0

    for fname in files:
        with open(os.path.join(fixed_dir, fname), "r", encoding="utf-8") as f:
            f_code = f.read()
        with open(os.path.join(buggy_dir, fname), "r", encoding="utf-8") as f:
            b_code = f.read()

        fs, ft, ff, fe, fto = run_isolated(f_code, test_code, test_class_name, dep_cp)
        bs, bt, bf, be, bto = run_isolated(b_code, test_code, test_class_name, dep_cp)

        if fs == "PASS":
            valid_fixed += 1
            is_caught = bs in ("FAIL", "TIMEOUT")
            if is_caught:
                true_caught += 1
                verdict = "CAUGHT (Bat duoc bug that)"
            else:
                verdict = "MISSED (Bo lot)"
        else:
            verdict = "INVALID (Ban fixed cung fail!)"

        print(
            f"  {fname:12} | fixed={fs:4} (f={ff},e={fe},t={fto}/{ft}) "
            f"| buggy={bs:7} (f={bf},e={be},t={bto}/{bt}) => {verdict}"
        )

    rate = (true_caught / len(files) * 100.0) if files else 0.0
    print("\n" + "=" * 75)
    print(f"TONG KET CHUAN XAC {matches[0]}:")
    print(f"  - Ban fixed PASS 100%       : {valid_fixed}/{len(files)}")
    print(f"  - Bat duoc bug THAT (True+) : {true_caught}/{len(files)} bugs ({rate:.1f}%)")
    print("=" * 75)


if __name__ == "__main__":
    main()