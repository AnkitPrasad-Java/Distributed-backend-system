package com.selfhealing.decision.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertEvent {
    private String nodeId;
    private String alertType;
    private String description;
    private double observedValue;
    private long timestamp;
}
