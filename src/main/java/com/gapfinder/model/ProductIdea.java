package com.gapfinder.model;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProductIdea {
    private int rank;
    private String name;
    private String coreFeature;
    private String targetUser;
    private String buildDifficulty;
    private String painEvidence;
}
