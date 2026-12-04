package com.example.Unit_Test_Generator.service.execution;

import com.example.Unit_Test_Generator.dto.response.Phase3ResponseDTO.FailedAssertionDTO;
import com.example.Unit_Test_Generator.dto.response.Phase3ResponseDTO.TestSummaryDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class ProcessRunnerService {

    private static final Logger logger = LoggerFactory.getLogger(ProcessRunnerService.class);

    // Đường dẫn cài đặt thực tế đã nghiệm thu trong tài liệu đề tài
    private static final String DEFAULT_MAVEN_CMD = "C:\\maven\\apache-maven-3.9.16\\bin\\mvn.cmd";
    private static final String DEFAULT_JAVA_HOME = "C:\\Program Files\\Java\\jdk-17.0.18";
    private static final String DEFAULT_JACOCO_AGENT = "C:\\jacoco\\lib\\jacocoagent.jar";

    public record ExecutionOutcome(
            int exitCode,
            boolean compilationError,
            String compilationErrorSnippet,
            TestSummaryDTO testSummary,
            List<FailedAssertionDTO> failedAssertions,
            String terminalOutput
    ) {}

    public ExecutionOutcome runMavenTest(Path workspaceDir) throws Exception {
        long startTime = System.currentTimeMillis();

        String mvnExecutable = resolveMavenExecutable();
        boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");

        List<String> command = new ArrayList<>();
        if (isWindows) {
            command.add("cmd.exe");
            command.add("/c");
            command.add(mvnExecutable);
        } else {
            command.add(mvnExecutable);
        }
        command.add("test");
        command.add("-B");

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(workspaceDir.toFile());
        pb.redirectErrorStream(true);

        // Đảm bảo biến môi trường JAVA_HOME trỏ đúng JDK 17 nếu có trên máy
        File configuredJdk = new File(DEFAULT_JAVA_HOME);
        if (configuredJdk.exists() && configuredJdk.isDirectory()) {
            pb.environment().put("JAVA_HOME", DEFAULT_JAVA_HOME);
        }

        StringBuilder outputBuilder = new StringBuilder();
        File jacocoJar = new File(DEFAULT_JACOCO_AGENT);
        if (jacocoJar.exists()) {
            outputBuilder.append("[INFO] Đã nhận diện JaCoCo Java Agent tại: ").append(DEFAULT_JACOCO_AGENT).append("\n");
        }
        outputBuilder.append("[INFO] Thư mục thực thi tạm: ").append(workspaceDir.toAbsolutePath()).append("\n");
        outputBuilder.append("[INFO] Đang chạy lệnh: ").append(String.join(" ", command)).append("\n\n");

        Process process = pb.start();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                outputBuilder.append(line).append("\n");
            }
        }

        boolean finished = process.waitFor(120, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("Lệnh `mvn test` chạy quá thời gian chờ (Timeout 120 giây).");
        }

        int exitCode = process.exitValue();
        long executionTimeMs = System.currentTimeMillis() - startTime;
        String terminalOutput = outputBuilder.toString();

        // 1. Kiểm tra lỗi biên dịch (COMPILATION ERROR)
        boolean isCompilationError = terminalOutput.contains("COMPILATION ERROR")
                || terminalOutput.contains("Fatal error compiling")
                || (exitCode != 0 && !Files.exists(workspaceDir.resolve("target/surefire-reports")));

        if (isCompilationError) {
            String snippet = extractCompilationErrorSnippet(terminalOutput);
            TestSummaryDTO emptySummary = new TestSummaryDTO(0, 0, 0, 0, executionTimeMs);
            return new ExecutionOutcome(exitCode, true, snippet, emptySummary, List.of(), terminalOutput);
        }

        // 2. Phân tích kết quả chạy JUnit từ thư mục target/surefire-reports/*.xml
        List<FailedAssertionDTO> failedAssertions = new ArrayList<>();
        int totalTests = 0;
        int failures = 0;
        int errors = 0;

        Path surefireDir = workspaceDir.resolve("target/surefire-reports");
        if (Files.exists(surefireDir)) {
            try (Stream<Path> xmlFiles = Files.list(surefireDir)) {
                List<Path> reports = xmlFiles
                        .filter(p -> p.getFileName().toString().startsWith("TEST-") && p.getFileName().toString().endsWith(".xml"))
                        .collect(Collectors.toList());

                DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
                for (Path reportPath : reports) {
                    DocumentBuilder db = dbf.newDocumentBuilder();
                    Document doc = db.parse(reportPath.toFile());
                    Element suite = doc.getDocumentElement();

                    totalTests += parseIntSafe(suite.getAttribute("tests"));
                    failures += parseIntSafe(suite.getAttribute("failures"));
                    errors += parseIntSafe(suite.getAttribute("errors"));

                    NodeList testCases = suite.getElementsByTagName("testcase");
                    for (int i = 0; i < testCases.getLength(); i++) {
                        Element tc = (Element) testCases.item(i);
                        String methodName = tc.getAttribute("name");

                        NodeList failureNodes = tc.getElementsByTagName("failure");
                        if (failureNodes.getLength() > 0) {
                            Element failEl = (Element) failureNodes.item(0);
                            String msg = failEl.getAttribute("message");
                            String type = failEl.getAttribute("type");
                            String detail = (msg != null && !msg.isBlank())
                                    ? msg
                                    : failEl.getTextContent().lines().findFirst().orElse("AssertionFailedError");
                            failedAssertions.add(new FailedAssertionDTO(methodName, type + ": " + detail));
                        }

                        NodeList errorNodes = tc.getElementsByTagName("error");
                        if (errorNodes.getLength() > 0) {
                            Element errEl = (Element) errorNodes.item(0);
                            String msg = errEl.getAttribute("message");
                            String type = errEl.getAttribute("type");
                            String detail = (msg != null && !msg.isBlank())
                                    ? msg
                                    : errEl.getTextContent().lines().findFirst().orElse("Runtime Exception trong Test");
                            failedAssertions.add(new FailedAssertionDTO(methodName, type + ": " + detail));
                            failures++;
                        }
                    }
                }
            } catch (Exception e) {
                logger.warn("Lỗi đọc báo cáo Surefire XML: {}", e.getMessage());
            }
        }

        int passed = Math.max(0, totalTests - failures);
        TestSummaryDTO summary = new TestSummaryDTO(totalTests, passed, failures, errors, executionTimeMs);

        return new ExecutionOutcome(exitCode, false, null, summary, failedAssertions, terminalOutput);
    }

    private String resolveMavenExecutable() {
        File configuredMvn = new File(DEFAULT_MAVEN_CMD);
        if (configuredMvn.exists()) {
            return configuredMvn.getAbsolutePath();
        }
        String mavenHome = System.getenv("MAVEN_HOME");
        if (mavenHome != null && !mavenHome.isBlank()) {
            File envMvn = new File(mavenHome, "bin\\mvn.cmd");
            if (envMvn.exists()) {
                return envMvn.getAbsolutePath();
            }
        }
        return "mvn";
    }

    private String extractCompilationErrorSnippet(String terminalOutput) {
        String[] lines = terminalOutput.split("\n");
        StringBuilder sb = new StringBuilder();
        boolean capturing = false;
        for (String line : lines) {
            if (line.contains("COMPILATION ERROR") || line.contains("[ERROR]")) {
                capturing = true;
            }
            if (capturing && (line.startsWith("[ERROR]") || line.contains(".java:["))) {
                sb.append(line).append("\n");
            }
        }
        String res = sb.toString().trim();
        if (res.isEmpty()) {
            int len = terminalOutput.length();
            return terminalOutput.substring(Math.max(0, len - 1500));
        }
        return res;
    }

    private int parseIntSafe(String val) {
        try {
            return Integer.parseInt(val);
        } catch (Exception e) {
            return 0;
        }
    }
}