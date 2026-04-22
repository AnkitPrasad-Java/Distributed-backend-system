package com.selfhealing.decision.consumer;

import com.selfhealing.decision.entity.Policy;
import com.selfhealing.decision.model.AlertEvent;
import com.selfhealing.decision.model.DecisionEvent;
import com.selfhealing.decision.repository.PolicyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@Slf4j
@RequiredArgsConstructor
public class AlertConsumer {

    private final PolicyRepository policyRepository;
    private final KafkaTemplate<String, DecisionEvent> kafkaTemplate;
    private final StringRedisTemplate redisTemplate;

    @Value("${self-healing.decisions-topic}")
    private String decisionsTopic;

    private static final String LOCK_PREFIX = "healing_lock:";

    @KafkaListener(topics = "${self-healing.alerts-topic}")
    public void consumeAlert(AlertEvent alert) {
        log.info("");
        log.info("========================================================================");
        log.info(">>> STEP 2: DECISION ENGINE RECEIVED ALERT <<<");
        log.info("Alert Type: {} from Node: {}", alert.getAlertType(), alert.getNodeId());

        policyRepository.findByAlertType(alert.getAlertType()).ifPresentOrElse(policy -> {
            log.info("Policy Found: Remediate with [{}]", policy.getActionToTake());
            if (acquireCooldownLock(alert.getNodeId(), alert.getAlertType(), policy.getCooldownSeconds())) {
                sendDecision(alert, policy);
            } else {
                log.warn("STATUS: SKIPPED (Reason: Cooldown lock is active)");
            }
        }, () -> {
            log.warn("STATUS: IGNORED (Reason: No policy found for this alert type)");
        });
        log.info("========================================================================");
        log.info("");
    }

    private boolean acquireCooldownLock(String nodeId, String alertType, int seconds) {
        String key = LOCK_PREFIX + nodeId + ":" + alertType;
        Boolean success = redisTemplate.opsForValue().setIfAbsent(key, "LOCKED", Duration.ofSeconds(seconds));
        return Boolean.TRUE.equals(success);
    }

    private void sendDecision(AlertEvent alert, Policy policy) {
        DecisionEvent decision = DecisionEvent.builder()
                .nodeId(alert.getNodeId())
                .action(policy.getActionToTake())
                .reason(alert.getDescription())
                .timestamp(System.currentTimeMillis())
                .build();

        log.info("Action: Sending Decision to Action Executor...");
        kafkaTemplate.send(decisionsTopic, alert.getNodeId(), decision);
    }
}
