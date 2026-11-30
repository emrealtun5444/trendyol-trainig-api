package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoAudit;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

@Profile("demo")
public interface DemoAuditRepository extends JpaRepository<DemoAudit, Long> {
    @Transactional(readOnly = true) long countByLabel(String label);
    @Modifying @Transactional
    @Query("""
            delete from DemoAudit a
            where a.label like concat(:prefix, '%')
            """)
    void deleteRunAudit(String prefix);
}
