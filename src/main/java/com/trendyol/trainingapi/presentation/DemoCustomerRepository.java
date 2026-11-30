package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoCustomer;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

@Profile("demo")
public interface DemoCustomerRepository extends JpaRepository<DemoCustomer, Long> {
    @Transactional(readOnly = true)
    @Query("""
            select c.name
            from DemoCustomer c
            where c.id = :customerId
            """)
    String storedName(Long customerId);
}
