package com.trendyol.trainingapi.presentation;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import javax.sql.DataSource;
import java.util.Map;
import java.util.UUID;

@Service @Profile("demo") @RequiredArgsConstructor
public class TransactionExamples {
    private final TransactionSteps steps;
    private final PlatformTransactionManager manager;
    private final EntityManager em;
    private final DataSource dataSource;
    private final DemoFixtureIds fixtureIds;
    private final DemoAuditRepository audits;

    public Object required() {
        var token = UUID.randomUUID().toString();
        try {
            new TransactionTemplate(manager).executeWithoutResult(tx -> {
                steps.required(token);
                throw new DemoRollback();
            });
        } catch (DemoRollback expected) { /* Inspect committed state outside the failed transaction. */ }
        return Map.of("committedRows", count(token), "sharedTransactionRolledBack", true);
    }
    public Object requiresNew() {
        var token = UUID.randomUUID().toString();
        try {
            new TransactionTemplate(manager).executeWithoutResult(tx -> {
                steps.required(token + "-outer");
                steps.requiresNew(token + "-inner");
                throw new DemoRollback();
            });
        } catch (DemoRollback expected) { }
        var result = Map.of("outerCommittedRows", count(token + "-outer"), "innerCommittedRows", count(token + "-inner"));
        cleanup(token);
        return result;
    }
    public Object supports() {
        return Map.of("outsideTransaction", steps.supports(), "insideTransaction", new TransactionTemplate(manager).execute(tx -> steps.supports()));
    }
    public Object notSupported() {
        return new TransactionTemplate(manager).execute(tx -> Map.of("before", TransactionSynchronizationManager.isActualTransactionActive(),
                "insideNotSupported", steps.notSupported(), "after", TransactionSynchronizationManager.isActualTransactionActive()));
    }
    public Object mandatory() {
        String rejected;
        try { steps.mandatory(); throw new IllegalStateException("MANDATORY should reject missing transaction"); }
        catch (IllegalTransactionStateException expected) { rejected = expected.getClass().getSimpleName(); }
        return Map.of("outsideException", rejected, "insideTransaction", new TransactionTemplate(manager).execute(tx -> steps.mandatory()));
    }
    public Object never() {
        boolean outside = steps.never();
        try { new TransactionTemplate(manager).execute(tx -> steps.never()); throw new IllegalStateException("NEVER should reject transaction"); }
        catch (IllegalTransactionStateException expected) { return Map.of("outsideTransaction", outside, "insideException", expected.getClass().getSimpleName()); }
    }
    public Object nestedJpa() {
        try {
            new TransactionTemplate(manager).executeWithoutResult(tx -> steps.nestedJpa());
            throw new IllegalStateException("Default JpaTransactionManager should reject savepoints");
        } catch (NestedTransactionNotSupportedException expected) {
            return Map.of("exception", expected.getClass().getSimpleName(), "note", "JPA persistence context savepoint rollback ile geri alınmaz; JDBC NESTED örneğine geç.");
        }
    }
    public Object nestedJdbc() {
        var jdbcManager = new DataSourceTransactionManager(dataSource);
        var jdbc = new JdbcTemplate(dataSource);
        var token = UUID.randomUUID().toString();
        new TransactionTemplate(jdbcManager).executeWithoutResult(outer -> {
            insertJdbc(jdbc, token + "-outer");
            var nested = new TransactionTemplate(jdbcManager);
            nested.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
            try {
                nested.executeWithoutResult(inner -> { insertJdbc(jdbc, token + "-inner"); throw new DemoRollback(); });
            } catch (DemoRollback expected) { /* Only the savepoint is rolled back. */ }
        });
        String countSql = "select count(*) from demo_identity_row where name = ?";
        SqlTrace.recordJdbc(countSql);
        int outerRows = jdbc.queryForObject(countSql, Integer.class, token + "-outer");
        SqlTrace.recordJdbc(countSql);
        int innerRows = jdbc.queryForObject(countSql, Integer.class, token + "-inner");
        String delete = "delete from demo_identity_row where name like ?";
        SqlTrace.recordJdbc(delete); jdbc.update(delete, token + "%");
        return Map.of("outerCommittedRows", outerRows, "innerCommittedRows", innerRows, "manager", "DataSourceTransactionManager", "savepoint", true);
    }
    private void insertJdbc(JdbcTemplate jdbc, String name) {
        String sql = "insert into demo_identity_row(name) values (?)";
        SqlTrace.recordJdbc(sql); jdbc.update(sql, name);
    }
    public Object checkedDefault() { return checked(false); }
    public Object rollbackFor() { return checked(true); }
    private Object checked(boolean rollback) {
        var token = UUID.randomUUID().toString();
        try {
            if (rollback) steps.rollbackChecked(token); else steps.defaultChecked(token);
        } catch (TransactionSteps.DemoCheckedException expected) { }
        long rows = count(token); cleanup(token);
        return Map.of("committedRows", rows, "rollbackForConfigured", rollback, "exceptionType", "checked");
    }
    public Object readOnly() { return steps.readOnly(fixtureIds.getCustomerId()); }
    public Object supportsCannotStartWriteTransaction() {
        boolean active = steps.supports(); // false: SUPPORTS creates no transaction.
        em.persist(new com.trendyol.trainingapi.presentation.model.DemoAudit("No transaction"));
        return Map.of("transactionActive", active);
    }
    public Object mandatoryWithoutTransaction() { return steps.mandatory(); }
    public Object mandatoryWithTransaction() { return new TransactionTemplate(manager).execute(tx -> Map.of("transactionActive", steps.mandatory())); }
    public Object neverInsideTransaction() { return new TransactionTemplate(manager).execute(tx -> steps.never()); }
    public Object neverOutsideTransaction() { return Map.of("transactionActive", steps.never()); }
    public Object writeWhileTransactionSuspended() {
        var token = UUID.randomUUID().toString();
        var jdbc = new JdbcTemplate(dataSource);
        try {
            new TransactionTemplate(manager).executeWithoutResult(outer -> {
                var suspended = new TransactionTemplate(manager);
                suspended.setPropagationBehavior(TransactionDefinition.PROPAGATION_NOT_SUPPORTED);
                suspended.executeWithoutResult(noTransaction -> insertJdbc(jdbc, token)); // Autocommit!
                throw new DemoRollback();
            });
        } catch (DemoRollback expected) { }
        String countSql = "select count(*) from demo_identity_row where name = ?";
        SqlTrace.recordJdbc(countSql);
        int rows = jdbc.queryForObject(countSql, Integer.class, token);
        String delete = "delete from demo_identity_row where name = ?";
        SqlTrace.recordJdbc(delete); jdbc.update(delete, token);
        return Map.of("rowsSurvivingOuterRollback", rows);
    }
    public Object timeout() {
        try { steps.timeout(); throw new IllegalStateException("Timeout was not enforced"); }
        catch (RuntimeException expected) {
            var cause = expected;
            boolean timedOut = false;
            for (Throwable t = cause; t != null; t = t.getCause()) {
                String message = String.valueOf(t.getMessage()).toLowerCase();
                if (message.contains("timeout") || message.contains("timed out")) timedOut = true;
            }
            if (!timedOut) throw expected;
            return Map.of("timeoutSeconds", 1, "exception", expected.getClass().getSimpleName(), "deadlineEnforcedAtNextQuery", true);
        }
    }
    private long count(String label) {
        return audits.countByLabel(label);
    }
    private void cleanup(String token) {
        audits.deleteRunAudit(token);
    }
    private static class DemoRollback extends RuntimeException {}
}
