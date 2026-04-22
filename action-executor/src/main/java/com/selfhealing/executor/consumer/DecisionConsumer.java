package com.selfhealing.executor.consumer;

import com.selfhealing.executor.model.DecisionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class DecisionConsumer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    
    @Value("${self-healing.audit-log-topic}")
    private String auditTopic;

    // Fixed pool for execution as per LLD
    private final ExecutorService actionPool = Executors.newFixedThreadPool(5);

    @KafkaListener(topics = "${self-healing.decisions-topic}")
    public void consumeDecision(DecisionEvent decision) {
        log.info("");
        log.info("========================================================================");
        log.info(">>> STEP 3: ACTION EXECUTOR RECEIVED DECISION <<<");
        log.info("Action Required: [{}]", decision.getAction());
        log.info("Target Node: {}", decision.getNodeId());
        log.info("Reason: {}", decision.getReason());
        log.info("Status: Queuing for execution...");
        log.info("========================================================================");
        log.info("");
        
        actionPool.submit(() -> performAction(decision));
    }

    private void performAction(DecisionEvent decision) {
        try {
            log.info(">>> [REMEDIATION] Starting {}...", decision.getAction());
            
            // Simulate I/O delay (e.g., calling Docker API)
            TimeUnit.SECONDS.sleep(3);
            
            log.info(">>> [REMEDIATION] COMPLETED: {} for {}", decision.getAction(), decision.getNodeId());
            
            // Send to Audit Log
            kafkaTemplate.send(auditTopic, decision.getNodeId(), "SUCCESS: " + decision.getAction());
            
        } catch (InterruptedException e) {
            log.error("Remediation interrupted", e);
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Remediation FAILED", e);
            kafkaTemplate.send(auditTopic, decision.getNodeId(), "FAILED: " + decision.getAction());
        }
    }
}
