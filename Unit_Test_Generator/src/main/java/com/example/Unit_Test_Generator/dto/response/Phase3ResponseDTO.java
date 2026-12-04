package com.example.Unit_Test_Generator.dto.response;

import java.util.ArrayList;
import java.util.List;

public class Phase3ResponseDTO {
    private String status; // SUCCESS | LOGIC_ERROR | COMPILATION_ERROR | COVERAGE_BELOW_THRESHOLD | SECURITY_VIOLATION
    private String message;
    private String securityViolationDetail;
    private String finalJunitCode;
    private int compileRetryCount;
    private int coverageRetryCount;
    private TestSummaryDTO testSummary;
    private List<FailedAssertionDTO> failedAssertions = new ArrayList<>();
    private CoverageMetricsDTO coverageMetrics;
    private LlmJudgeResultDTO llmJudge;
    private List<IterationLogDTO> iterationLogs = new ArrayList<>();
    private String terminalOutput;

    public record TestSummaryDTO(
            int totalTests,
            int passed,
            int failures,
            int errors,
            long executionTimeMs
    ) {}

    public record FailedAssertionDTO(
            String testMethod,
            String errorMessage
    ) {}

    public record CoverageMetricsDTO(
            double lineCoverage,
            double branchCoverage,
            double instructionCoverage,
            double methodCoverage,
            int coveredLines,
            int totalLines,
            int coveredBranches,
            int totalBranches,
            double expectedCoverage,
            boolean meetsThreshold,
            String uncoveredDetails
    ) {}

    public record CriterionScoreDTO(
            int id,
            String name,
            String englishName,
            double score,
            String reason
    ) {}

    public record LlmJudgeResultDTO(
            double overallScore,
            String summaryComment,
            List<CriterionScoreDTO> criteria
    ) {}

    public record IterationLogDTO(
            int step,
            String status, // SUCCESS | ERROR | INFO
            String title,
            String detail
    ) {}

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSecurityViolationDetail() {
        return securityViolationDetail;
    }

    public void setSecurityViolationDetail(String securityViolationDetail) {
        this.securityViolationDetail = securityViolationDetail;
    }

    public String getFinalJunitCode() {
        return finalJunitCode;
    }

    public void setFinalJunitCode(String finalJunitCode) {
        this.finalJunitCode = finalJunitCode;
    }

    public int getCompileRetryCount() {
        return compileRetryCount;
    }

    public void setCompileRetryCount(int compileRetryCount) {
        this.compileRetryCount = compileRetryCount;
    }

    public int getCoverageRetryCount() {
        return coverageRetryCount;
    }

    public void setCoverageRetryCount(int coverageRetryCount) {
        this.coverageRetryCount = coverageRetryCount;
    }

    public TestSummaryDTO getTestSummary() {
        return testSummary;
    }

    public void setTestSummary(TestSummaryDTO testSummary) {
        this.testSummary = testSummary;
    }

    public List<FailedAssertionDTO> getFailedAssertions() {
        return failedAssertions;
    }

    public void setFailedAssertions(List<FailedAssertionDTO> failedAssertions) {
        this.failedAssertions = failedAssertions;
    }

    public CoverageMetricsDTO getCoverageMetrics() {
        return coverageMetrics;
    }

    public void setCoverageMetrics(CoverageMetricsDTO coverageMetrics) {
        this.coverageMetrics = coverageMetrics;
    }

    public LlmJudgeResultDTO getLlMJudge() {
        return llmJudge;
    }

    public LlmJudgeResultDTO getLlmJudge() {
        return llmJudge;
    }

    public void setLlmJudge(LlmJudgeResultDTO llmJudge) {
        this.llmJudge = llmJudge;
    }

    public List<IterationLogDTO> getIterationLogs() {
        return iterationLogs;
    }

    public void setIterationLogs(List<IterationLogDTO> iterationLogs) {
        this.iterationLogs = iterationLogs;
    }

    public String getTerminalOutput() {
        return terminalOutput;
    }

    public void setTerminalOutput(String terminalOutput) {
        this.terminalOutput = terminalOutput;
    }
}