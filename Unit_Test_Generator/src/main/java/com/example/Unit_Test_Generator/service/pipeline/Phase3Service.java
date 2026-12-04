package com.example.Unit_Test_Generator.service.pipeline;

import com.example.Unit_Test_Generator.dto.gemini.TestScenario;
import com.example.Unit_Test_Generator.dto.request.Phase3RequestDTO;
import com.example.Unit_Test_Generator.dto.response.Phase3ResponseDTO;
import com.example.Unit_Test_Generator.dto.response.Phase3ResponseDTO.*;
import com.example.Unit_Test_Generator.exception.CompilationErrorException;
import com.example.Unit_Test_Generator.exception.LogicAssertionException;
import com.example.Unit_Test_Generator.service.ai.GeminiService;
import com.example.Unit_Test_Generator.service.ai.PromptBuilderService;
import com.example.Unit_Test_Generator.service.execution.JacocoParserService;
import com.example.Unit_Test_Generator.service.execution.ProcessRunnerService;
import com.example.Unit_Test_Generator.util.FileUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class Phase3Service {

    private static final Logger logger = LoggerFactory.getLogger(Phase3Service.class);
    private static final int MAX_COMPILE_RETRIES = 3;
    private static final int MAX_COVERAGE_RETRIES = 3;

    private final ProcessRunnerService processRunnerService;
    private final JacocoParserService jacocoParserService;
    private final Phase2Service phase2Service;
    private final GeminiService geminiService;
    private final PromptBuilderService promptBuilderService;
    private final ObjectMapper mapper;

    public Phase3Service(
            ProcessRunnerService processRunnerService,
            JacocoParserService jacocoParserService,
            Phase2Service phase2Service,
            GeminiService geminiService,
            PromptBuilderService promptBuilderService
    ) {
        this.processRunnerService = processRunnerService;
        this.jacocoParserService = jacocoParserService;
        this.phase2Service = phase2Service;
        this.geminiService = geminiService;
        this.promptBuilderService = promptBuilderService;
        this.mapper = new ObjectMapper();
    }

    public Phase3ResponseDTO executePhase3Pipeline(Phase3RequestDTO request) {
        Phase3ResponseDTO response = new Phase3ResponseDTO();
        List<IterationLogDTO> logs = new ArrayList<>();
        StringBuilder fullTerminalLog = new StringBuilder();

        String javaCode = request.getJavaCode() != null ? request.getJavaCode() : "";
        String currentJunitCode = FileUtil.cleanMarkdownCode(request.getJunitCode());
        int expectedCoverage = request.getExpectedCoverage() > 0 ? request.getExpectedCoverage() : 80;
        int stepCounter = 1;

        // =========================================================================
        // BƯỚC 1: BỘ LỌC BẢO MẬT TĨNH (REGEX FILTER - HARD BLOCKING)
        // =========================================================================
        String securityCheckSource = FileUtil.scanSecurityViolation(javaCode);
        String securityCheckTest = FileUtil.scanSecurityViolation(currentJunitCode);
        if (securityCheckSource != null || securityCheckTest != null) {
            String violation = securityCheckSource != null ? securityCheckSource : securityCheckTest;
            logs.add(new IterationLogDTO(
                    stepCounter,
                    "ERROR",
                    "Chặn bảo mật tĩnh (Regex Filter)",
                    "Phát hiện từ khóa nguy hiểm: " + violation
            ));
            response.setStatus("SECURITY_VIOLATION");
            response.setMessage("Tiến trình bị hủy do vi phạm bộ lọc bảo mật tĩnh (Regex Filter).");
            response.setSecurityViolationDetail(violation);
            response.setFinalJunitCode(currentJunitCode);
            response.setIterationLogs(logs);
            response.setTerminalOutput("[SECURITY BLOCK] Hệ thống từ chối thực thi do phát hiện từ khóa nguy hiểm: " + violation);
            return response;
        }

        logs.add(new IterationLogDTO(
                stepCounter++,
                "SUCCESS",
                "Vượt qua Bộ lọc Bảo mật (Regex Filter)",
                "Không phát hiện lời gọi hệ thống nguy hiểm (Runtime.exec, File, Socket, System.exit,...)."
        ));

        // =========================================================================
        // BƯỚC 2: THỰC THI NGẦM & RẼ NHÁNH TỰ ĐỘNG (A / B / C)
        // =========================================================================
        int compileRetries = 0;
        int coverageRetries = 0;
        Path workspaceDir = null;
        ProcessRunnerService.ExecutionOutcome lastOutcome = null;
        CoverageMetricsDTO latestCoverage = null;

        mainLoop:
        while (true) {
            try {
                // Kiểm tra lại bảo mật nếu AI vừa sinh lại code mới
                String recheckSecurity = FileUtil.scanSecurityViolation(currentJunitCode);
                if (recheckSecurity != null) {
                    response.setStatus("SECURITY_VIOLATION");
                    response.setMessage("Mã JUnit do AI sửa chứa từ khóa vi phạm bảo mật: " + recheckSecurity);
                    response.setSecurityViolationDetail(recheckSecurity);
                    break;
                }

                // Lưu file .java vào thư mục tạm và chạy ProcessBuilder `mvn test`
                workspaceDir = FileUtil.prepareMavenWorkspace(javaCode, currentJunitCode);
                lastOutcome = processRunnerService.runMavenTest(workspaceDir);

                fullTerminalLog.append("\n========================================================\n")
                        .append("[LẦN CHẠY #").append(stepCounter - 1)
                        .append(" | Sửa cú pháp: ").append(compileRetries)
                        .append("/3 | Bổ sung độ phủ: ").append(coverageRetries).append("/3]\n")
                        .append("========================================================\n")
                        .append(lastOutcome.terminalOutput()).append("\n");

                response.setTestSummary(lastOutcome.testSummary());

                // Kiểm tra nếu có lỗi biên dịch (ném CompilationErrorException -> Rẽ nhánh B)
                if (lastOutcome.compilationError()) {
                    throw new CompilationErrorException(lastOutcome.compilationErrorSnippet());
                }

                // Kiểm tra nếu có lỗi AssertionFailedError (ném LogicAssertionException -> Rẽ nhánh A)
                if (!lastOutcome.failedAssertions().isEmpty() || lastOutcome.testSummary().failures() > 0) {
                    throw new LogicAssertionException("Phát hiện lỗi AssertionFailedError trong quá trình đối chiếu với Checklist kiểm thử đã duyệt.");
                }

                // =========================================================================
                // RẼ NHÁNH C: TEST PASS 100% -> ĐO LƯỜNG ĐỘ PHỦ JACOCO (C0, C1)
                // =========================================================================
                latestCoverage = jacocoParserService.parseCoverage(workspaceDir, expectedCoverage);
                response.setCoverageMetrics(latestCoverage);

                logs.add(new IterationLogDTO(
                        stepCounter++,
                        "SUCCESS",
                        "Chạy mvn test Pass 100% & Đo độ phủ JaCoCo",
                        String.format(
                                "Test Pass: %d/%d. Độ phủ dòng (C0): %.1f%%, Độ phủ nhánh (C1): %.1f%% (Kỳ vọng: %d%%).",
                                lastOutcome.testSummary().passed(),
                                lastOutcome.testSummary().totalTests(),
                                latestCoverage.lineCoverage(),
                                latestCoverage.branchCoverage(),
                                expectedCoverage
                        )
                ));

                // Kiểm tra ngưỡng độ phủ so với yêu cầu
                if (latestCoverage.meetsThreshold()) {
                    response.setStatus("SUCCESS");
                    response.setMessage(String.format(
                            "Thực thi thành công! Bộ kiểm thử Pass 100%% và đạt độ phủ dòng C0 = %.1f%% (Kỳ vọng >= %d%%).",
                            latestCoverage.lineCoverage(),
                            expectedCoverage
                    ));
                    break mainLoop;
                }

                // Nếu chưa đạt ngưỡng độ phủ -> Lặp bổ sung Test Case (Tối đa 3 lần)
                if (coverageRetries < MAX_COVERAGE_RETRIES) {
                    coverageRetries++;
                    logs.add(new IterationLogDTO(
                            stepCounter++,
                            "INFO",
                            String.format("Rẽ nhánh C: Độ phủ C0 (%.1f%%) < %d%% -> Bổ sung Test (Lần %d/%d)",
                                    latestCoverage.lineCoverage(), expectedCoverage, coverageRetries, MAX_COVERAGE_RETRIES),
                            "Yêu cầu AI phân tích các dòng/nhánh chưa được phủ (" + latestCoverage.uncoveredDetails() + ") để viết thêm hàm @Test."
                    ));

                    String codeBeforeCoverageEnhance = currentJunitCode;
                    try {
                        String enhancedCode = phase2Service.enhanceCoverageJUnitCode(
                                javaCode,
                                request.getScenarios(),
                                currentJunitCode,
                                latestCoverage.lineCoverage(),
                                latestCoverage.branchCoverage(),
                                expectedCoverage,
                                latestCoverage.uncoveredDetails()
                        );
                        currentJunitCode = FileUtil.cleanMarkdownCode(enhancedCode);
                        continue mainLoop;
                    } catch (Exception ex) {
                        logger.warn("Không thể gọi AI sinh bổ sung độ phủ ở lần {}: {}", coverageRetries, ex.getMessage());
                        currentJunitCode = codeBeforeCoverageEnhance;
                        response.setStatus("COVERAGE_BELOW_THRESHOLD");
                        response.setMessage(String.format(
                                "Test Pass 100%% nhưng độ phủ dòng thực tế đạt %.1f%% (Chưa đạt ngưỡng kỳ vọng %d%%).",
                                latestCoverage.lineCoverage(),
                                expectedCoverage
                        ));
                        break mainLoop;
                    }
                } else {
                    response.setStatus("COVERAGE_BELOW_THRESHOLD");
                    response.setMessage(String.format(
                            "Test Pass 100%%. Sau %d lần tự động bổ sung ca kiểm thử, độ phủ dòng C0 đạt %.1f%% (Ngưỡng kỳ vọng: %d%%).",
                            MAX_COVERAGE_RETRIES,
                            latestCoverage.lineCoverage(),
                            expectedCoverage
                    ));
                    break mainLoop;
                }

            } catch (LogicAssertionException logicEx) {
                // =========================================================================
                // RẼ NHÁNH A: LỖI LOGIC (ASSERTION FAILED) -> BẺ GÃY VÒNG LẶP NGAY LẬP TỨC
                // =========================================================================
                logger.warn("Rẽ nhánh A - Phát hiện lỗi logic: {}", logicEx.getMessage());
                if (workspaceDir != null) {
                    try {
                        latestCoverage = jacocoParserService.parseCoverage(workspaceDir, expectedCoverage);
                        response.setCoverageMetrics(latestCoverage);
                    } catch (Exception ignored) {
                    }
                }
                List<FailedAssertionDTO> failedList = lastOutcome != null ? lastOutcome.failedAssertions() : List.of();
                response.setFailedAssertions(failedList);
                response.setStatus("LOGIC_ERROR");
                response.setMessage("CẢNH BÁO ĐỎ (Rẽ nhánh A): Code Java sai logic so với Đặc tả đã duyệt! Hệ thống đã bẻ gãy vòng lặp, nghiêm cấm AI tự sửa lệnh Assert.");

                logs.add(new IterationLogDTO(
                        stepCounter++,
                        "ERROR",
                        "Rẽ nhánh A: Phát hiện Lỗi Logic (AssertionFailedError) - Bẻ gãy vòng lặp",
                        "Số ca kiểm thử thất bại: " + failedList.size() + ". Giữ nguyên Checklist kiểm thử đã duyệt để bảo vệ tính trung thực của kiểm thử."
                ));
                break mainLoop;

            } catch (CompilationErrorException compileEx) {
                // =========================================================================
                // RẼ NHÁNH B: LỖI CÚ PHÁP / BIÊN DỊCH -> NÉM VỀ PHA 2 ĐỂ AI TỰ FIX (TỐI ĐA 3 LẦN)
                // =========================================================================
                if (compileRetries < MAX_COMPILE_RETRIES) {
                    compileRetries++;
                    logs.add(new IterationLogDTO(
                            stepCounter++,
                            "ERROR",
                            String.format("Rẽ nhánh B: Lỗi biên dịch -> AI tự động sửa lỗi (Lần %d/%d)", compileRetries, MAX_COMPILE_RETRIES),
                            compileEx.getMessage()
                    ));

                    try {
                        String fixedCode = phase2Service.fixCompilationError(
                                javaCode,
                                request.getScenarios(),
                                currentJunitCode,
                                compileEx.getMessage()
                        );
                        currentJunitCode = FileUtil.cleanMarkdownCode(fixedCode);
                        continue mainLoop;
                    } catch (Exception aiEx) {
                        logger.error("Lỗi khi gọi AI sửa lỗi biên dịch: ", aiEx);
                    }
                }

                response.setStatus("COMPILATION_ERROR");
                response.setMessage("Rẽ nhánh B: Mã kiểm thử JUnit vẫn gặp lỗi biên dịch sau " + compileRetries + " lần AI tự động sửa.");
                logs.add(new IterationLogDTO(
                        stepCounter++,
                        "ERROR",
                        "Dừng tiến trình do vượt quá số lần tự sửa lỗi biên dịch",
                        "Bạn có thể nhấn 'Quay lại Pha 2' ở bên dưới để tự tay chỉnh sửa nhanh mã JUnit."
                ));
                break mainLoop;

            } catch (Exception unexpectedEx) {
                logger.error("Lỗi thực thi Pha 3: ", unexpectedEx);
                response.setStatus("COMPILATION_ERROR");
                response.setMessage("Lỗi hệ thống khi thực thi ngầm: " + unexpectedEx.getMessage());
                logs.add(new IterationLogDTO(
                        stepCounter++,
                        "ERROR",
                        "Lỗi thực thi tiến trình",
                        unexpectedEx.getMessage()
                ));
                break mainLoop;
            }
        }

        // =========================================================================
        // BƯỚC 3: GỌI AI TRỌNG TÀI (LLM JUDGE) CHẤM 9 TIÊU CHÍ CHẤT LƯỢNG
        // =========================================================================
        if (!"SECURITY_VIOLATION".equals(response.getStatus()) && !"COMPILATION_ERROR".equals(response.getStatus())) {
            try {
                LlmJudgeResultDTO judgeResult = evaluateWithLlmJudge(
                        javaCode,
                        request.getSpec(),
                        request.getScenarios(),
                        currentJunitCode,
                        latestCoverage,
                        response.getStatus()
                );
                response.setLlmJudge(judgeResult);
                logs.add(new IterationLogDTO(
                        stepCounter++,
                        "SUCCESS",
                        "Hoàn tất Đánh giá Đa chiều (LLM Judge - 9 Tiêu chí)",
                        String.format("Điểm chất lượng trung bình đạt %.1f / 10.0.", judgeResult.overallScore())
                ));
            } catch (Exception judgeEx) {
                logger.warn("Không thể lấy kết quả chấm điểm từ LLM Judge: {}", judgeEx.getMessage());
                logs.add(new IterationLogDTO(
                        stepCounter++,
                        "INFO",
                        "Bỏ qua bước chấm điểm tự động LLM Judge",
                        "Chi tiết: " + judgeEx.getMessage()
                ));
            }
        }

        response.setFinalJunitCode(currentJunitCode);
        response.setCompileRetryCount(compileRetries);
        response.setCoverageRetryCount(coverageRetries);
        response.setIterationLogs(logs);
        response.setTerminalOutput(fullTerminalLog.toString().trim());
        return response;
    }

    private LlmJudgeResultDTO evaluateWithLlmJudge(
            String javaCode,
            String spec,
            List<TestScenario> scenarios,
            String junitCode,
            CoverageMetricsDTO coverage,
            String executionStatus
    ) throws Exception {
        String systemInstruction = promptBuilderService.getPhase3LlmJudgeInstruction();

        String coverageSummary = coverage != null
                ? String.format("Độ phủ dòng (C0): %.1f%%, Độ phủ nhánh (C1): %.1f%%", coverage.lineCoverage(), coverage.branchCoverage())
                : "Chưa có dữ liệu độ phủ";

        String userPrompt = "1. ĐẶC TẢ NGHIỆP VỤ GỐC:\n" + spec +
                "\n\n2. DANH SÁCH CHECKLIST KIỂM THỬ PHÁC THẢO ĐÃ DUYỆT (PHA 1):\n" + mapper.writeValueAsString(scenarios) +
                "\n\n3. MÃ NGUỒN JAVA CẦN KIỂM THỬ:\n" + javaCode +
                "\n\n4. MÃ NGUỒN JUNIT TEST CASE THỰC THI:\n" + junitCode +
                "\n\n5. KẾT QUẢ CHẠY THỰC TẾ & JACOCO:\nTrạng thái: " + executionStatus + " | " + coverageSummary;

        ObjectNode rootNode = mapper.createObjectNode();
        ObjectNode systemInstructionNode = rootNode.putObject("systemInstruction");
        ArrayNode partsSystemArray = systemInstructionNode.putArray("parts");
        partsSystemArray.addObject().put("text", systemInstruction);

        ArrayNode contentsArray = rootNode.putArray("contents");
        ObjectNode contentObj = contentsArray.addObject();
        contentObj.put("role", "user");
        ArrayNode partsUserArray = contentObj.putArray("parts");
        partsUserArray.addObject().put("text", userPrompt);

        ObjectNode generationConfig = rootNode.putObject("generationConfig");
        generationConfig.put("responseMimeType", "application/json");
        generationConfig.put("temperature", 0.2);

        String rawResponse = geminiService.executeApiCall(mapper.writeValueAsString(rootNode));
        JsonNode responseNode = mapper.readTree(rawResponse);

        String jsonText = null;
        if (responseNode.has("candidates") && responseNode.get("candidates").isArray() && !responseNode.get("candidates").isEmpty()) {
            JsonNode firstCandidate = responseNode.get("candidates").get(0);
            JsonNode parts = firstCandidate.path("content").path("parts");
            if (parts.isArray() && !parts.isEmpty()) {
                jsonText = parts.get(0).path("text").asText();
            }
        }

        if (jsonText == null || jsonText.isBlank()) {
            throw new RuntimeException("LLM Judge không trả về nội dung JSON.");
        }

        String cleanedJson = FileUtil.cleanMarkdownCode(jsonText);
        JsonNode judgeJson = mapper.readTree(cleanedJson);

        String summaryComment = judgeJson.path("summaryComment").asText("Bộ kiểm thử đã được đánh giá dựa trên 9 tiêu chí học thuật.");
        List<CriterionScoreDTO> criteriaList = new ArrayList<>();
        JsonNode criteriaNode = judgeJson.path("criteria");

        double sumScore = 0.0;
        if (criteriaNode.isArray()) {
            for (JsonNode item : criteriaNode) {
                int id = item.path("id").asInt(criteriaList.size() + 1);
                String name = item.path("name").asText("Tiêu chí #" + id);
                String englishName = item.path("englishName").asText("");
                double score = Math.max(0.0, Math.min(10.0, item.path("score").asDouble(8.0)));
                String reason = item.path("reason").asText("");
                sumScore += score;
                criteriaList.add(new CriterionScoreDTO(id, name, englishName, score, reason));
            }
        }

        double overallScore = !criteriaList.isEmpty()
                ? Math.round((sumScore / criteriaList.size()) * 10.0) / 10.0
                : judgeJson.path("overallScore").asDouble(8.0);

        return new LlmJudgeResultDTO(overallScore, summaryComment, criteriaList);
    }
}