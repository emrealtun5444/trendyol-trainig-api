package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service @Profile("demo") @RequiredArgsConstructor
public class JdbcTransactionSteps {
    private final JdbcTemplate jdbc;

    @Transactional(transactionManager = "demoJdbcTransactionManager", propagation = Propagation.NESTED)
    public void nested(String label) {
        String sql = """
                insert into demo_identity_row (name)
                values (?)
                """;
        SqlTrace.recordJdbc(sql);
        jdbc.update(sql, label);
        throw new InnerFailure(); // Roll back only this savepoint.
    }

    public static class InnerFailure extends RuntimeException {}
}
