package com.example.Unit_Test_Generator.controller;

import com.example.Unit_Test_Generator.dto.gemini.TestScenarioResponse;
import com.example.Unit_Test_Generator.dto.request.Phase1RequestDTO;
import com.example.Unit_Test_Generator.dto.request.Phase2RequestDTO;
import com.example.Unit_Test_Generator.dto.request.Phase3RequestDTO;
import com.example.Unit_Test_Generator.dto.response.Phase3ResponseDTO;
import com.example.Unit_Test_Generator.service.pipeline.Phase1Service;
import com.example.Unit_Test_Generator.service.pipeline.Phase2Service;
import com.example.Unit_Test_Generator.service.pipeline.Phase3Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/test")
@CrossOrigin(origins = "*")
public class TestPipelineController {

    private static final Logger logger = LoggerFactory.getLogger(TestPipelineController.class);
    private final Phase1Service phase1Service;
    private final Phase2Service phase2Service;
    private final Phase3Service phase3Service;

    public TestPipelineController(
            Phase1Service phase1Service,
            Phase2Service phase2Service,
            Phase3Service phase3Service
    ) {
        this.phase1Service = phase1Service;
        this.phase2Service = phase2Service;
        this.phase3Service = phase3Service;
    }

    @PostMapping("/generate-scenarios")
    public ResponseEntity<?> generateScenarios(@RequestBody Phase1RequestDTO request) {
        try {
            logger.info("Pha 1: Phân tích Đặc tả nghiệp vụ...");
            TestScenarioResponse response = phase1Service.generateTestScenarios(request.getSpec());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Lỗi sinh kịch bản Gemini: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/generate-junit")
    public ResponseEntity<?> generateJUnitCode(@RequestBody Phase2RequestDTO request) {
        try {
            logger.info("Pha 2: Nhận yêu cầu sinh mã JUnit...");
            // Trả về trực tiếp chuỗi String (Plain Text), không bọc trong Map hay JSON
            String codeResult = phase2Service.generateJUnitCode(request);
            return ResponseEntity.ok(codeResult);
        } catch (Exception e) {
            logger.error("Lỗi sinh code JUnit: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/execute-phase3")
    public ResponseEntity<?> executePhase3(@RequestBody Phase3RequestDTO request) {
        try {
            logger.info("Pha 3: Bắt đầu thực thi ngầm mvn test, đo độ phủ JaCoCo và chấm điểm LLM Judge...");
            Phase3ResponseDTO response = phase3Service.executePhase3Pipeline(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Lỗi thực thi Pha 3: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", e.getMessage()));
        }
    }
}