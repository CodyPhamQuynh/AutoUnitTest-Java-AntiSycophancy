package com.example.Unit_Test_Generator.dto.request;

import com.example.Unit_Test_Generator.dto.gemini.TestScenario;
import java.util.List;

public class Phase2RequestDTO {
    private String javaCode;
    private List<TestScenario> scenarios;
    public String getJavaCode() { return javaCode; }
    public void setJavaCode(String javaCode) { this.javaCode = javaCode; }
    public List<TestScenario> getScenarios() { return scenarios; }
    public void setScenarios(List<TestScenario> scenarios) { this.scenarios = scenarios; }
}