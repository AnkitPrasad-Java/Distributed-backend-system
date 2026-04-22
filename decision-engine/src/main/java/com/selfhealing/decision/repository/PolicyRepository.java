package com.selfhealing.decision.repository;

import com.selfhealing.decision.entity.Policy;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PolicyRepository extends JpaRepository<Policy, Long> {
    Optional<Policy> findByAlertType(String alertType);
}
