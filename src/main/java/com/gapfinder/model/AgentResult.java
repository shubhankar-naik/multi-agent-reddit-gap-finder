package com.gapfinder.model;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AgentResult {
    private String agentName;
    private String status; // PENDING, RUNNING, DONE, ERROR
    private String output;
}
