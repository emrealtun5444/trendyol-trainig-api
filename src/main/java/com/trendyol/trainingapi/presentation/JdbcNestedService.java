package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service @Profile("demo") @RequiredArgsConstructor
public class JdbcNestedService {
    private final JdbcTemplate jdbc;
    private final JdbcTransactionSteps steps;

    @Transactional(transactionManager = "demoJdbcTransactionManager", propagation = Propagation.REQUIRED)
    public void completeOuterAfterInnerFailure(String token) {
        String sql = """
                insert into demo_identity_row (name)
                values (?)
                """;
        SqlTrace.recordJdbc(sql);
        jdbc.update(sql, token + "-outer");
        try {
            steps.nested(token + "-inner"); // Separate Spring bean: the annotation runs through its proxy.
        } catch (JdbcTransactionSteps.InnerFailure expected) {
            // The outer write can still commit after the inner savepoint rollback.
        }
    }
}
