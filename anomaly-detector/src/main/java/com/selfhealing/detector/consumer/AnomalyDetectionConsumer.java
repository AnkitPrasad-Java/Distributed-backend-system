package com.selfhealing.detector.consumer;

import com.selfhealing.detector.model.AlertEvent;
import com.selfhealing.detector.model.MetricEvent;
import com.selfhealing.detector.service.SlidingWindowMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class AnomalyDetectionConsumer {

    private final KafkaTemplate<String, AlertEvent> kafkaTemplate;
    
    @Value("${self-healing.alerts-topic}")
    private String alertsTopic;

    @Value("${self-healing.z-score-threshold}")
    private double zScoreThreshold;

    @Value("${self-healing.window-size}")
    private int windowSize;

    // Map: nodeId + metricName -> SlidingWindowMetrics
    private final Map<String, SlidingWindowMetrics> metricWindows = new ConcurrentHashMap<>();

    // Map: nodeId -> lastSeenTimestamp
    private final Map<String, Long> lastSeenNodes = new ConcurrentHashMap<>();

    @KafkaListener(topics = "${self-healing.metrics-topic}")
    public void consumeMetric(MetricEvent event) {
        lastSeenNodes.put(event.getNodeId(), System.currentTimeMillis());

        if ("heartbeat".equals(event.getMetricName())) {
            return; // Just updating last seen is enough for heartbeats
        }

        String key = event.getNodeId() + ":" + event.getMetricName();
        SlidingWindowMetrics window = metricWindows.computeIfAbsent(key, k -> new SlidingWindowMetrics(windowSize));

        double zScore = window.calculateZScore(event.getValue());
        log.trace("Metric: {}, Value: {}, Z-Score: {}", key, event.getValue(), zScore);

        if (window.isFull() && zScore > zScoreThreshold) {
            triggerAlert(event, zScore);
        }

        window.add(event.getValue());
    }

    @org.springframework.scheduling.annotation.Scheduled(fixedRate = 5000)
    public void checkNodeHealth() {
        long now = System.currentTimeMillis();
        lastSeenNodes.forEach((nodeId, lastSeen) -> {
            if (now - lastSeen > 10000) { // 10 seconds timeout
                log.error("");
                log.info("========================================================================");
                log.info(">>> STEP 1: NODE OFFLINE DETECTED <<<");
                log.info("Node ID: {}", nodeId);
                log.info("Status: Silent for {}ms", (now - lastSeen));
                log.info("Action: Triggering RESTART alert...");
                log.info("========================================================================");
                log.info("");

                triggerNodeOfflineAlert(nodeId);
                lastSeenNodes.remove(nodeId); // Remove to prevent repeated alerts until it comes back
            }
        });
    }

    private void triggerNodeOfflineAlert(String nodeId) {
        AlertEvent alert = AlertEvent.builder()
                .nodeId(nodeId)
                .alertType("NODE_OFFLINE")
                .description("Node has stopped sending metrics/heartbeats for >10 seconds")
                .observedValue(0.0)
                .timestamp(System.currentTimeMillis())
                .build();

        kafkaTemplate.send(alertsTopic, nodeId, alert);
    }

    private void triggerAlert(MetricEvent event, double zScore) {
        String alertType = determineAlertType(event.getMetricName());
        AlertEvent alert = AlertEvent.builder()
                .nodeId(event.getNodeId())
                .alertType(alertType)
                .description(String.format("Anomaly detected in %s. Z-Score: %.2f", event.getMetricName(), zScore))
                .observedValue(event.getValue())
                .timestamp(System.currentTimeMillis())
                .build();

        log.info("");
        log.info("========================================================================");
        log.info(">>> STEP 1: ANOMALY DETECTED <<<");
        log.info("Type: {}, Metric: {}, Value: {}", alertType, event.getMetricName(), event.getValue());
        log.info("Reason: {}", alert.getDescription());
        log.info("Action: Sending Alert to Decision Engine...");
        log.info("========================================================================");
        log.info("");
        
        kafkaTemplate.send(alertsTopic, event.getNodeId(), alert);
    }

    private String determineAlertType(String metricName) {
        return switch (metricName) {
            case "cpu_load" -> "CPU_SPIKE";
            case "memory_usage" -> "MEMORY_LEAK";
            case "thread_count" -> "THREAD_POOL_EXHAUSTION";
            default -> "GENERIC_ANOMALY";
        };
    }
}
