package com.selfhealing.decision.config;

import com.selfhealing.decision.entity.Policy;
import com.selfhealing.decision.repository.PolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final PolicyRepository policyRepository;

    @Override
    public void run(String... args) {
        if (policyRepository.count() == 0) {
            policyRepository.saveAll(List.of(
                Policy.builder().alertType("CPU_SPIKE").actionToTake("SCALE_UP").cooldownSeconds(60).build(),
                Policy.builder().alertType("MEMORY_LEAK").actionToTake("RESTART_SERVICE").cooldownSeconds(60).build(),
                Policy.builder().alertType("THREAD_POOL_EXHAUSTION").actionToTake("RESTART_SERVICE").cooldownSeconds(60).build(),
                Policy.builder().alertType("NODE_OFFLINE").actionToTake("RESTART_SERVICE").cooldownSeconds(60).build()
            ));
        } else if (policyRepository.findByAlertType("NODE_OFFLINE").isEmpty()) {
            policyRepository.save(Policy.builder().alertType("NODE_OFFLINE").actionToTake("RESTART_SERVICE").cooldownSeconds(60).build());
        }
    }
}
