package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service @Profile("demo") @RequiredArgsConstructor
public class DemoRunner {
    private final FetchExamples fetch;
    private final QueryExamples query;
    private final EntityExamples entities;
    private final CacheExamples cache;
    private final TransactionExamples transactions;
    private final PlatformTransactionManager manager;
    private final DemoLessons lessons;
    private final DemoFixtureIds fixtureIds;
    private final CustomerReadService customerReads;
    public record Result(DemoCase.Description demo, Object data, int sqlStatementCount, int selectCount,
                         int jdbcBatchExecutions, List<String> sql, long elapsedMs, List<String> formattedSql) {}
    public record Execution(String outcome, Result result) {}
    public record Comparison(DemoLessons.Description lesson, Execution bad, Execution good) {}

    // Serializes presentation cases so shared L2-cache measurements remain reproducible.
    public synchronized Result run(DemoCase demo) {
        if (demo == DemoCase.OSIV) return runAction(demo, lessons.lesson(demo).bad()).result();
        boolean controlsTransactions = demo == DemoCase.L2 || demo.id.startsWith("tx-") || java.util.EnumSet.of(DemoCase.LAZY, DemoCase.EAGER, DemoCase.SELECT,
                DemoCase.BATCH, DemoCase.SUBSELECT, DemoCase.JOIN_MAPPING, DemoCase.JOIN_FETCH, DemoCase.GRAPH,
                DemoCase.INTERFACE, DemoCase.RECORD, DemoCase.PAGE, DemoCase.SLICE, DemoCase.COLLECTION_PAGE, DemoCase.SPEC, DemoCase.NATIVE, DemoCase.L1).contains(demo);
        return measure(demo, () -> execute(demo), !controlsTransactions, null).result();
    }
    public synchronized Comparison compare(DemoCase demo) {
        var lesson = lessons.lesson(demo);
        return new Comparison(lessons.describe(demo), runAction(demo, lesson.bad()), runAction(demo, lesson.good()));
    }
    private Execution runAction(DemoCase demo, DemoLessons.Action action) {
        return measure(demo, action::invoke, action.outerTransaction(), action.expectedException());
    }
    private Execution measure(DemoCase demo, Supplier<Object> action, boolean outerTransaction, Class<? extends RuntimeException> expectedException) {
        long start = System.nanoTime();
        SqlTrace.begin();
        SqlTrace.Measurement measurement;
        Object data;
        String outcome = "completed";
        try {
            if (!outerTransaction) data = action.get();
            else data = new TransactionTemplate(manager).execute(tx -> {
                var result = action.get();
                // All entity mutations are visible within the case, then rolled back for repeatability.
                tx.setRollbackOnly();
                return result;
            });
            if (expectedException != null) throw new IllegalStateException("Expected " + expectedException.getSimpleName() + " was not thrown");
        } catch (RuntimeException failure) {
            Throwable matching = null;
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (expectedException != null && expectedException.isInstance(cause)) { matching = cause; break; }
            }
            if (matching == null) throw failure; // Unexpected bugs must never be presented as teaching outcomes.
            outcome = "expected-error";
            data = Map.of("exception", matching.getClass().getSimpleName(), "message", String.valueOf(matching.getMessage()));
        } finally { measurement = SqlTrace.end(); }
        var sql = List.copyOf(measurement.sql);
        return new Execution(outcome, new Result(demo.description(), data, sql.size(),
                (int) sql.stream().filter(s -> s.stripLeading().toLowerCase().startsWith("select")).count(),
                measurement.batches, sql, (System.nanoTime() - start) / 1_000_000,
                sql.stream().map(DemoSqlFormatting::format).toList()));
    }
    private Object execute(DemoCase demo) {
        return switch (demo) {
            case LAZY -> fetch.orderDetail(fixtureIds.getOrderId()); case EAGER -> fetch.orderHeadersWithEagerMapping(); case SELECT -> fetch.orderListWithoutFetchPlan();
            case BATCH -> fetch.orderListWithBatch(); case SUBSELECT -> fetch.orderListWithSubselect(); case JOIN_MAPPING -> fetch.orderCustomerHeader(fixtureIds.getOrderId());
            case JOIN_FETCH -> fetch.orderListWithItems(); case GRAPH -> fetch.orderListUsingEntityGraph(); case OSIV -> throw new IllegalStateException("OSIV uses the real non-transactional service path");
            case INTERFACE -> query.interfaceProjection(); case RECORD -> query.recordProjection(); case PAGE -> query.page();
            case SLICE -> query.slice(); case COLLECTION_PAGE -> query.collectionPage(); case SPEC -> query.specification(); case NATIVE -> query.nativeQuery();
            case CASCADE_PERSIST -> entities.cascadePersist(); case CASCADE_MERGE -> entities.cascadeMerge();
            case CASCADE_REMOVE -> entities.cascadeRemove(); case CASCADE_ALL -> entities.cascadeAll(); case ORPHAN -> entities.orphanRemoval();
            case RELATIONSHIPS -> entities.relationships(); case MAPPED -> entities.mappedSuperclass(); case SINGLE -> entities.singleTable();
            case JOINED -> entities.joinedTable(); case TABLE -> entities.tablePerClass(); case LIFECYCLE -> entities.lifecycle();
            case SEQUENCE -> entities.sequenceBatch(); case IDENTITY -> entities.identityInsert(); case L1 -> customerReads.readTwice(fixtureIds.getCustomerId());
            case L2 -> cache.secondLevelCache(); case INDEX -> entities.indexes();
            case REQUIRED -> transactions.required(); case REQUIRES_NEW -> transactions.requiresNew(); case SUPPORTS -> transactions.supports();
            case NOT_SUPPORTED -> transactions.notSupported(); case MANDATORY -> transactions.mandatory(); case NEVER -> transactions.never();
            case NESTED_JPA -> transactions.nestedJpa(); case NESTED_JDBC -> transactions.nestedJdbc(); case READONLY -> transactions.readOnly();
            case TIMEOUT -> transactions.timeout(); case CHECKED -> transactions.checkedDefault(); case ROLLBACK_FOR -> transactions.rollbackFor();
        };
    }
}
