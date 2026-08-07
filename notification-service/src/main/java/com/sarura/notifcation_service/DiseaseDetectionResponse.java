package com.sarura.notifcation_service;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class DiseaseDetectionResponse {
    @JsonProperty("result")
    private Result result;
}

@Data
class Result {
    @JsonProperty("disease")
    private Disease disease;
}

@Data
class Disease {
    @JsonProperty("suggestions")
    private List<DiseaseSuggestion> suggestions;
}

@Data
class DiseaseSuggestion {
    @JsonProperty("name")
    private String name;
    @JsonProperty("probability")
    private double probability;
    @JsonProperty("details")
    private DiseaseDetails details;
}

@Data
class DiseaseDetails {
    @JsonProperty("local_name")
    private String localName;
    @JsonProperty("description")
    private String description;
    @JsonProperty("url")
    private String url;
    @JsonProperty("treatment")
    private Map<String, List<String>> treatment;
}
