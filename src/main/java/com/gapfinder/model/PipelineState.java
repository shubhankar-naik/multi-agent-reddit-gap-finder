package com.gapfinder.model;

import lombok.Data;
import java.util.List;
import java.util.ArrayList;

@Data
public class PipelineState {
    private String sessionId;
    private String keyword;
    private String overallStatus; // RUNNING, DONE, ERROR
    private List<AgentResult> agents = new ArrayList<>();
    private List<ProductIdea> topIdeas = new ArrayList<>();
}
