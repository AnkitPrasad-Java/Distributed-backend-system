package com.selfhealing.decision.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecisionEvent {
    private String nodeId;
    private String action;
    private String reason;
    private long timestamp;
}
