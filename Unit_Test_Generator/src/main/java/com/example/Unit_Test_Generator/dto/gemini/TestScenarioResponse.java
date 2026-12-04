package com.example.Unit_Test_Generator.dto.gemini;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TestScenarioResponse(
        @JsonProperty("test_scenarios")
        List<TestScenario> testScenarios,

        @JsonProperty("highlighted_spec")
        String highlightedSpec
) {
    public TestScenarioResponse(List<TestScenario> testScenarios) {
        this(testScenarios, null);
    }
}