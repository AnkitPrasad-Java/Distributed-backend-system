package com.selfhealing.node.service;

import com.selfhealing.node.model.MetricEvent;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.lang.management.ThreadMXBean;

@Service
@Slf4j
@RequiredArgsConstructor
public class TelemetryService {

    private final KafkaTemplate<String, MetricEvent> kafkaTemplate;
    private final MeterRegistry meterRegistry;

    @Value("${self-healing.node-id}")
    private String nodeId;

    @Value("${self-healing.telemetry-topic}")
    private String topic;

    private final OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
    private final ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

    @Scheduled(fixedRate = 2000)
    public void emitTelemetry() {
        sendMetric("cpu_load", getCpuLoad());
        sendMetric("memory_usage", getMemoryUsage());
        sendMetric("thread_count", (double) threadBean.getThreadCount());
        sendMetric("heartbeat", 1.0);
    }

    private void sendMetric(String name, double value) {
        MetricEvent event = MetricEvent.builder()
                .nodeId(nodeId)
                .metricName(name)
                .value(value)
                .timestamp(System.currentTimeMillis())
                .build();

        log.debug("Emitting metric: {}", event);
        kafkaTemplate.send(topic, nodeId, event);
    }

    private double getCpuLoad() {
        // Simple mock for CPU load if OS bean doesn't provide it
        if (osBean instanceof com.sun.management.OperatingSystemMXBean sunBean) {
            return sunBean.getProcessCpuLoad() * 100;
        }
        return osBean.getSystemLoadAverage();
    }

    private double getMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();
        return (double) usedMemory / runtime.maxMemory() * 100;
    }
}
