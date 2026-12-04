package com.example.Unit_Test_Generator.dto.request;

import com.example.Unit_Test_Generator.dto.gemini.TestScenario;
import java.util.List;

public class Phase3RequestDTO {
    private String javaCode;
    private String spec;
    private int expectedCoverage;
    private List<TestScenario> scenarios;
    private String junitCode;

    public String getJavaCode() {
        return javaCode;
    }

    public void setJavaCode(String javaCode) {
        this.javaCode = javaCode;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public int getExpectedCoverage() {
        return expectedCoverage;
    }

    public void setExpectedCoverage(int expectedCoverage) {
        this.expectedCoverage = expectedCoverage;
    }

    public List<TestScenario> getScenarios() {
        return scenarios;
    }

    public void setScenarios(List<TestScenario> scenarios) {
        this.scenarios = scenarios;
    }

    public String getJunitCode() {
        return junitCode;
    }

    public void setJunitCode(String junitCode) {
        this.junitCode = junitCode;
    }
}