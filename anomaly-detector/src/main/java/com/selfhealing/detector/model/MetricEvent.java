package com.selfhealing.detector.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetricEvent {
    private String nodeId;
    private String metricName;
    private double value;
    private long timestamp;
}
