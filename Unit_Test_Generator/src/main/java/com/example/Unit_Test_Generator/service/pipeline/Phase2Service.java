package com.example.Unit_Test_Generator.service.pipeline;

import com.example.Unit_Test_Generator.dto.gemini.TestScenario;
import com.example.Unit_Test_Generator.dto.request.Phase2RequestDTO;
import com.example.Unit_Test_Generator.service.ai.GeminiService;
import com.example.Unit_Test_Generator.service.ai.PromptBuilderService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class Phase2Service {

    private final GeminiService geminiService;
    private final PromptBuilderService promptBuilder;
    private final ObjectMapper mapper;

    public Phase2Service(GeminiService geminiService, PromptBuilderService promptBuilder) {
        this.geminiService = geminiService;
        this.promptBuilder = promptBuilder;
        this.mapper = new ObjectMapper();
    }

    // Đánh số thứ tự tường minh (Checklist #1, #2...) để AI gắn vào @DisplayName("[Checklist #X]...")
    private String serializeNumberedChecklist(List<TestScenario> scenarios) throws Exception {
        ArrayNode numberedArray = mapper.createArrayNode();
        if (scenarios != null) {
            for (int i = 0; i < scenarios.size(); i++) {
                TestScenario s = scenarios.get(i);
                ObjectNode itemNode = mapper.createObjectNode();
                itemNode.put("checklist_stt", "Checklist #" + (i + 1));
                itemNode.put("scenario_name", s.scenarioName());
                itemNode.put("input_data", s.inputData());
                itemNode.put("expected_output", s.expectedOutput());
                itemNode.put("flow_type", s.flowType());
                numberedArray.add(itemNode);
            }
        }
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(numberedArray);
    }

    public String generateJUnitCode(Phase2RequestDTO request) throws Exception {
        String systemInstruction = promptBuilder.getPhase2Instruction();

        String userPrompt = "MÃ NGUỒN JAVA ĐẦU VÀO:\n" + request.getJavaCode() +
                "\n\nDANH SÁCH CHECKLIST KIỂM THỬ PHÁC THẢO ĐÃ PHÊ DUYỆT (JSON - HIỆN THỰC HÓA THÀNH CÁC HÀM @Test VÀ GẮN @DisplayName(\"[Checklist #STT]...\")):\n" +
                serializeNumberedChecklist(request.getScenarios());

        return callGeminiForPlainText(systemInstruction, userPrompt);
    }

    // Hỗ trợ Pha 3 - Rẽ nhánh B: Tự động sửa lỗi cú pháp / biên dịch (Tối đa 3 lần)
    public String fixCompilationError(
            String javaCode,
            List<TestScenario> scenarios,
            String brokenJunitCode,
            String compilerErrorLog
    ) throws Exception {
        String systemInstruction = promptBuilder.getPhase3FixCompileInstruction();

        String userPrompt = "MÃ NGUỒN JAVA GỐC:\n" + javaCode +
                "\n\nDANH SÁCH CHECKLIST KIỂM THỬ PHÁC THẢO ĐÃ DUYỆT:\n" + serializeNumberedChecklist(scenarios) +
                "\n\nMÃ JUNIT ĐANG BỊ LỖI BIÊN DỊCH:\n" + brokenJunitCode +
                "\n\nCHI TIẾT LỖI TỪ MAVEN COMPILER:\n" + compilerErrorLog;

        return callGeminiForPlainText(systemInstruction, userPrompt);
    }

    // Hỗ trợ Pha 3 - Rẽ nhánh C: Tự động sinh bổ sung Test Case khi chưa đạt ngưỡng độ phủ JaCoCo (Tối đa 3 lần)
    public String enhanceCoverageJUnitCode(
            String javaCode,
            List<TestScenario> scenarios,
            String currentJunitCode,
            double currentLineCoverage,
            double currentBranchCoverage,
            int expectedCoverage,
            String uncoveredDetails
    ) throws Exception {
        String systemInstruction = promptBuilder.getPhase3EnhanceCoverageInstruction();

        String userPrompt = "MÃ NGUỒN JAVA GỐC:\n" + javaCode +
                "\n\nDANH SÁCH CHECKLIST KIỂM THỬ PHÁC THẢO ĐÃ DUYỆT:\n" + serializeNumberedChecklist(scenarios) +
                "\n\nMÃ JUNIT HIỆN TẠI (ĐÃ PASS NHƯNG THIẾU ĐỘ PHỦ):\n" + currentJunitCode +
                "\n\nTHÔNG TIN ĐỘ PHỦ JACOCO HIỆN TẠI:\n" +
                "- Độ phủ dòng (C0): " + currentLineCoverage + "% (Yêu cầu >= " + expectedCoverage + "%)\n" +
                "- Độ phủ nhánh (C1): " + currentBranchCoverage + "%\n" +
                "- Các dòng/nhánh chưa được phủ: " + uncoveredDetails;

        return callGeminiForPlainText(systemInstruction, userPrompt);
    }

    private String callGeminiForPlainText(String systemInstruction, String userPrompt) throws Exception {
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
        generationConfig.put("temperature", 0.2);
        generationConfig.put("maxOutputTokens", 4096);

        String requestBody = mapper.writeValueAsString(rootNode);
        String rawResponse = geminiService.executeApiCall(requestBody);

        JsonNode responseNode = mapper.readTree(rawResponse);
        JsonNode partsNode = responseNode.path("candidates").path(0).path("content").path("parts");

        String resultCode = null;
        if (partsNode.isArray()) {
            for (JsonNode part : partsNode) {
                if (!part.path("thought").asBoolean(false) && part.has("text")) {
                    resultCode = part.get("text").asText();
                }
            }
        }

        if (resultCode != null && !resultCode.isBlank()) {
            return resultCode;
        }

        throw new RuntimeException("Không tìm thấy nội dung code trả về từ API Gemini.");
    }
}