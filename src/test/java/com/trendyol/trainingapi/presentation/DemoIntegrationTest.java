package com.trendyol.trainingapi.presentation;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class DemoIntegrationTest {
    @Autowired DemoRunner runner;
    @Autowired EntityManager em;
    @Autowired PlatformTransactionManager manager;
    @Autowired DemoLessons lessons;
    @Autowired DemoSources sources;
    @Autowired DemoFixtureIds fixtureIds;
    @Autowired org.springframework.core.env.Environment environment;
    @Autowired tools.jackson.databind.ObjectMapper json;
    @org.springframework.boot.test.web.server.LocalServerPort int port;

    @Test void demoPageSwaggerSourcesAndHttpExecutionWork() throws Exception {
        var client = java.net.http.HttpClient.newHttpClient();
        for (String path : java.util.List.of("/demo/index.html", "/demo/app.js", "/demo/presentation.css", "/demo/vendor/highlight.min.js", "/api/demo/cases", "/api/demo/sources", "/api/demo/lessons/fetch-select", "/api/demo/sources/FetchViews.java", "/v3/api-docs", "/swagger-ui/index.html", "/h2-console/", "/api/order/all", "/api/order/1")) {
            var response = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + path)).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(path).isEqualTo(200);
            assertThat(response.body()).isNotBlank();
        }
        var response = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + "/api/demo/cases/fetch-join"))
                .POST(java.net.http.HttpRequest.BodyPublishers.noBody()).build(), java.net.http.HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"selectCount\":1", "\"items\":18");
        var missing = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + "/api/demo/cases/missing"))
                .POST(java.net.http.HttpRequest.BodyPublishers.noBody()).build(), java.net.http.HttpResponse.BodyHandlers.ofString());
        assertThat(missing.statusCode()).isEqualTo(404);
    }
    @Test void originalOrderUpdateDoesNotInsertDuplicateRows() throws Exception {
        var client = java.net.http.HttpClient.newHttpClient();
        var update = java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + "/api/order/1"))
                .header("Content-Type", "application/json")
                .PUT(java.net.http.HttpRequest.BodyPublishers.ofString("{\"status\":\"SHIPPED\"}")).build();
        var response = client.send(update, java.net.http.HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        new TransactionTemplate(manager).executeWithoutResult(tx -> {
            assertThat(em.createQuery("select count(o) from OrderEntity o", Long.class).getSingleResult()).isEqualTo(1L);
            var order = em.find(com.trendyol.trainingapi.infrastracture.persistence.entity.OrderEntity.class, 1L);
            assertThat(order.getStatus()).isEqualTo(com.trendyol.trainingapi.infrastracture.persistence.entity.enm.Status.SHIPPED);
            order.changeStatus(com.trendyol.trainingapi.infrastracture.persistence.entity.enm.Status.CREATED);
        });
    }
    @Test void homeKeepsTheSelectedScenarioAndCodeViewInTheBrowserUrl() throws Exception {
        var client = java.net.http.HttpClient.newHttpClient();
        var response = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + "/?view=code&case=fetch-select"))
                .GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Location")).isEmpty();
        assertThat(response.body()).contains("id=\"repository-layer\"", "/demo/app.js");
    }
    @Test void orderDetailsFailNaturallyWithoutTransactionAndSucceedWithOsivDisabled() throws Exception {
        assertThat(environment.getProperty("spring.jpa.open-in-view", Boolean.class)).isFalse();
        var client = java.net.http.HttpClient.newHttpClient();
        var base = "http://localhost:" + port + "/api/presentation/orders/" + fixtureIds.getOrderId();
        var wrong = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/without-transaction")).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
        assertThat(wrong.statusCode()).isEqualTo(500);
        assertThat(wrong.body()).contains("LazyInitializationException", "\"openInView\":false");
        for (String path : java.util.List.of(base, base + "/with-items")) {
            var response = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(path)).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(json.readTree(response.body()).get("items").size()).isEqualTo(3);
        }
        var lazy = runner.compare(DemoCase.LAZY);
        assertThat(lazy.bad().outcome()).isEqualTo("expected-error");
        assertThat(lazy.lesson().bad().code()).doesNotContain("em.clear", "em.detach", "Hibernate.initialize");
        assertThat(lazy.lesson().good().code()).contains("@Transactional(readOnly = true)", "OrderCard.from");
        assertThat(lazy.good().result().data()).isInstanceOf(OrderCard.class);
    }

    @ParameterizedTest(name = "{0} runs twice without changing the fixture")
    @EnumSource(DemoCase.class)
    void allCasesAreRepeatable(DemoCase demo) {
        for (int i = 0; i < 2; i++) {
            var result = runner.run(demo);
            assertThat(result.data()).isNotNull();
            assertThat(result.demo().id()).isEqualTo(demo.id);
            assertFixture();
        }
    }
    @ParameterizedTest(name = "{0}: incorrect and correct code run against the same fixture")
    @EnumSource(DemoCase.class)
    void everySlideCaseHasExecutableRepeatableComparisons(DemoCase demo) {
        var description = lessons.describe(demo);
        assertThat(description.pitfall()).isNotBlank();
        assertThat(description.recommendation()).isNotBlank();
        assertThat(description.entities().explanation()).isNotBlank();
        assertThat(description.repositories().explanation()).isNotBlank();
        var supportingCode = new java.util.ArrayList<DemoCodeDetails.Code>(description.details().definitions());
        supportingCode.addAll(description.details().transactions().bad());
        supportingCode.addAll(description.details().transactions().good());
        for (var code : supportingCode) {
            assertThat(code.explanation()).isNotBlank();
            assertThat(code.kind()).isIn("bad", "good", "shared");
            var snippet = code.source();
            var actual = sources.read(snippet.file()).split("\n", -1);
            var lines = snippet.code().split("\n", -1);
            for (int i = 0; i < lines.length; i++) assertThat(lines[i].strip()).isEqualTo(actual[snippet.line() + i - 1].strip());
            assertThat(snippet.highlights()).isNotEmpty();
            for (var mark : snippet.highlights()) assertThat(mark.line()).isBetween(snippet.line(), snippet.line() + lines.length - 1);
        }
        for (var repository : java.util.stream.Stream.concat(description.repositories().bad().stream(), description.repositories().good().stream()).toList()) {
            var snippet = repository.source();
            assertThat(repository.kind()).isIn("bad", "good", "shared");
            assertThat(repository.explanation()).isNotBlank();
            assertThat(snippet.highlights()).isNotEmpty();
            var actualLines = sources.read(snippet.file()).split("\n", -1);
            var snippetLines = snippet.code().split("\n", -1);
            for (int line = 0; line < snippetLines.length; line++) {
                assertThat(snippetLines[line].strip()).as("%s:%s", snippet.file(), snippet.line() + line)
                        .isEqualTo(actualLines[snippet.line() + line - 1].strip());
            }
            for (var mark : snippet.highlights()) {
                assertThat(mark.line()).isBetween(snippet.line(), snippet.line() + snippetLines.length - 1);
            }
        }
        var designs = java.util.stream.Stream.concat(description.entities().bad().stream(), description.entities().good().stream()).toList();
        for (var design : designs) {
            assertThat(design.source().code()).contains("class " + design.title());
            assertThat(design.source().code()).containsAnyOf("@Entity", "@MappedSuperclass");
            assertThat(design.source().line()).isPositive();
        }
        for (var snippet : java.util.List.of(description.bad(), description.good())) {
            assertThat(snippet.code()).contains(snippet.method() + "(");
            assertThat(sources.read(snippet.file())).contains(snippet.method() + "(");
            assertThat(snippet.line()).isPositive();
            assertThat(snippet.highlights()).isNotEmpty();
            for (var mark : snippet.highlights()) {
                assertThat(mark.line()).isBetween(snippet.line(), snippet.line() + snippet.code().split("\n", -1).length - 1);
                assertThat(mark.reason()).isNotBlank();
            }
        }
        for (int i = 0; i < 2; i++) {
            var comparison = runner.compare(demo);
            assertThat(comparison.bad().result().data()).isNotNull();
            assertThat(comparison.good().result().data()).isNotNull();
            assertThat(comparison.good().outcome()).isEqualTo("completed");
            assertFixture();
        }
    }
    @Test void repositorySnippetsShowTheActualFetchPlansAndMethodCalls() {
        var select = lessons.describe(DemoCase.SELECT);
        var bad = select.repositories().bad().getFirst();
        var good = select.repositories().good().getFirst();
        assertThat(bad.inherited()).isFalse();
        assertThat(bad.kind()).isEqualTo("bad");
        assertThat(bad.source().code()).contains("findAllByOrderById();").doesNotContain("@Query", "join fetch");
        assertThat(good.kind()).isEqualTo("good");
        assertThat(good.source().code()).contains("@Query(\"\"\"", "left join fetch o.items", "findAllWithItems();");
        assertThat(markedCode(good.source())).contains("join fetch o.items");
        assertThat(select.bad().code()).contains(bad.calledMethod() + "(");
        assertThat(select.good().code()).contains(good.calledMethod() + "(");
        var graph = lessons.describe(DemoCase.GRAPH).repositories().good().getFirst();
        assertThat(graph.source().code()).contains("@EntityGraph(attributePaths = \"items\")", "findByStatusInOrderById");
        assertThat(markedCode(graph.source())).contains("@EntityGraph");
        var page = lessons.describe(DemoCase.COLLECTION_PAGE).repositories();
        assertThat(page.bad()).isEmpty();
        assertThat(page.good()).extracting(DemoRepositoryCodes.Code::calledMethod).containsExactly("pageIds", "fetchItemsByIds");
    }
    @Test void inheritedRepositoryMethodsAndDirectJpaExamplesAreExplainedHonestly() {
        var lazy = lessons.describe(DemoCase.LAZY).repositories();
        for (var repository : java.util.List.of(lazy.bad().getFirst(), lazy.good().getFirst())) {
            assertThat(repository.inherited()).isTrue();
            assertThat(repository.kind()).isEqualTo("shared");
            assertThat(repository.calledMethod()).isEqualTo("findById");
            assertThat(repository.source().code()).contains("extends JpaRepository<DemoOrder, Long>")
                    .doesNotContain("findAllWithItems", "findById(");
            assertThat(repository.explanation()).contains("miras alınır");
        }
        var spec = lessons.describe(DemoCase.SPEC).repositories().good().getFirst();
        assertThat(spec.inherited()).isTrue();
        assertThat(markedCode(spec.source())).contains("JpaSpecificationExecutor");
        var cascade = lessons.describe(DemoCase.CASCADE_PERSIST).repositories();
        assertThat(cascade.bad()).isEmpty();
        assertThat(cascade.good()).isEmpty();
        assertThat(cascade.explanation()).contains("EntityManager/JPA");
    }
    @Test void projectionDefinitionsMatchTheRepositoryReturnTypes() {
        var interfaceTypes = lessons.describe(DemoCase.INTERFACE).details().definitions();
        assertThat(interfaceTypes).extracting(DemoCodeDetails.Code::title).containsExactly("OrderView", "OrderSummary");
        assertThat(interfaceTypes.getFirst().source().code()).contains("Long getId()", "String getStatus()");
        assertThat(interfaceTypes.getLast().source().code()).contains("record OrderSummary", "Long id", "String status");
        assertThat(lessons.describe(DemoCase.RECORD).repositories().good().getFirst().source().code())
                .contains("select new com.trendyol.trainingapi.presentation.OrderSummary(", "o.id,", "o.status", "\n");
        for (var demo : java.util.List.of(DemoCase.PAGE, DemoCase.SLICE, DemoCase.EAGER)) {
            assertThat(lessons.describe(demo).details().definitions()).extracting(DemoCodeDetails.Code::title).contains("OrderSummary");
        }
    }
    @Test void tableDesignsShowTheLiveColumnsKeysAndRowsForEachInheritanceStrategy() {
        var single = lessons.describe(DemoCase.SINGLE).tables();
        assertThat(single.tables()).hasSize(1);
        var table = single.tables().getFirst();
        assertThat(table.columns()).extracting(DemoTableDesigns.Column::name).contains("payment_type", "card_last_four", "created_at", "amount");
        assertThat(table.rows()).hasSize(1);
        assertThat(table.rows().getFirst()).contains("CARD", "1234", "100");
        var mapped = lessons.describe(DemoCase.MAPPED).tables();
        assertThat(mapped.tables()).extracting(DemoTableDesigns.Table::name).containsExactly("demo_single_payment");
        assertThat(mapped.tables().getFirst().columns()).anyMatch(c -> c.name().equals("created_at") && c.focus());
        var joined = lessons.describe(DemoCase.JOINED).tables();
        assertThat(joined.relations()).contains(new DemoTableDesigns.Relation("demo_joined_card", "id", "demo_joined_payment", "id"));
        assertThat(joined.tables().getLast().columns()).anyMatch(c -> c.name().equals("id") && c.primaryKey() && c.foreignKey());
        assertThat(joined.tables().getLast().columns()).extracting(DemoTableDesigns.Column::name).doesNotContain("amount", "created_at");
        var perClass = lessons.describe(DemoCase.TABLE).tables();
        assertThat(perClass.relations()).isEmpty();
        assertThat(perClass.tables().getFirst().rows()).isEmpty();
        assertThat(perClass.tables().getLast().rows().getFirst()).contains("300", "9012");
        for (var concrete : perClass.tables()) assertThat(concrete.columns()).extracting(DemoTableDesigns.Column::name).contains("id", "amount", "created_at");
        assertThat(lessons.describe(DemoCase.SELECT).tables()).isNull();
    }
    @Test void rollbackAndPropagationDisplayTheAnnotationsThatActuallyRun() throws Exception {
        var rollback = runner.compare(DemoCase.ROLLBACK_FOR);
        var annotations = rollback.lesson().details().transactions();
        assertThat(annotations.bad().getFirst().source().code()).contains("@Transactional", "audits.saveAndFlush", "throw new DemoCheckedException()").doesNotContain("rollbackFor");
        assertThat(markedCode(annotations.good().getFirst().source())).contains("@Transactional(rollbackFor = DemoCheckedException.class)");
        assertThat(data(rollback.bad().result())).containsEntry("committedRows", 1L);
        assertThat(data(rollback.good().result())).containsEntry("committedRows", 0L);
        assertThat(rollback.lesson().details().definitions().getFirst().source().code()).contains("extends Exception");
        for (var demo : java.util.List.of(DemoCase.REQUIRED, DemoCase.REQUIRES_NEW, DemoCase.SUPPORTS, DemoCase.NOT_SUPPORTED, DemoCase.MANDATORY, DemoCase.NEVER, DemoCase.NESTED_JPA, DemoCase.NESTED_JDBC)) {
            var layer = lessons.describe(demo).details().transactions();
            assertThat(layer.bad()).isNotEmpty(); assertThat(layer.good()).isNotEmpty();
            for (var code : layer.good()) assertThat(markedCode(code.source())).contains("@Transactional", "propagation = Propagation.");
        }
        var nested = runner.compare(DemoCase.NESTED_JDBC);
        assertThat(data(nested.good().result())).containsEntry("outerCommittedRows", 1).containsEntry("innerCommittedRows", 0);
        assertThat(nested.lesson().details().transactions().good().getLast().source().code())
                .contains("transactionManager = \"demoJdbcTransactionManager\"", "propagation = Propagation.NESTED");
        assertFixture();
    }
    @Test void formattedSqlRetainsMeasuredStatementsAndParameters() {
        var result = runner.run(DemoCase.JOIN_FETCH);
        assertThat(result.selectCount()).isEqualTo(1);
        assertThat(result.formattedSql()).hasSameSizeAs(result.sql());
        assertThat(result.formattedSql().getFirst()).contains("\n", "demo_order", "demo_item");
        var nativeQuery = runner.compare(DemoCase.NATIVE).good().result();
        assertThat(nativeQuery.formattedSql().getFirst()).contains("?");
        assertThat(DemoSqlFormatting.format("select id from demo_order where status = '' OR 1=1 --'"))
                .contains("\n", "OR 1=1", "--'");
        assertThat(DemoSqlFormatting.format("select '--literal' from demo_order"))
                .contains("'--literal'");
    }
    @Test void entityDesignsShowAnnotationsThatActuallyControlTheCases() {
        var batch = lessons.describe(DemoCase.BATCH).entities();
        assertThat(batch.sameMapping()).isFalse();
        assertThat(batch.good().getFirst().source().code()).contains("@BatchSize(size = 3)");
        assertThat(lessons.describe(DemoCase.SUBSELECT).entities().good().getFirst().source().code()).contains("@Fetch(FetchMode.SUBSELECT)");
        assertThat(lessons.describe(DemoCase.ORPHAN).entities().bad().getFirst().source().code()).doesNotContain("orphanRemoval = true");
        assertThat(lessons.describe(DemoCase.ORPHAN).entities().good().getFirst().source().code()).contains("orphanRemoval = true");
        assertThat(lessons.describe(DemoCase.IDENTITY).entities().bad().getFirst().source().code()).contains("GenerationType.IDENTITY");
        assertThat(lessons.describe(DemoCase.IDENTITY).entities().good().getFirst().source().code()).contains("GenerationType.SEQUENCE");
        assertThat(lessons.describe(DemoCase.JOINED).entities().good().getFirst().source().code()).contains("InheritanceType.JOINED");
        assertThat(lessons.describe(DemoCase.SELECT).entities().sameMapping()).isTrue();
        assertThat(lessons.describe(DemoCase.MANDATORY).entities().good()).isEmpty();
    }
    @Test void highlightedLinesPointToTheMistakeAndTheRepair() {
        var spec = lessons.describe(DemoCase.SPEC);
        assertThat(markedCode(spec.bad())).contains("spec =").doesNotContain("Specification<DemoOrder> spec =");
        assertThat(markedCode(spec.good())).contains("created.and(email)");
        var batch = lessons.describe(DemoCase.BATCH);
        assertThat(markedCode(batch.entities().good().getFirst().source())).contains("@BatchSize(size = 3)");
        var identity = lessons.describe(DemoCase.IDENTITY);
        assertThat(markedCode(identity.entities().bad().getFirst().source())).contains("GenerationType.IDENTITY");
        assertThat(markedCode(identity.entities().good().getFirst().source())).contains("GenerationType.SEQUENCE");
        var relationships = runner.compare(DemoCase.RELATIONSHIPS);
        assertThat(data(relationships.bad().result())).containsEntry("itemsAfterReload", 0).containsEntry("childHasOrder", false);
        assertThat(data(relationships.good().result())).containsEntry("itemsAfterReload", 1).containsEntry("childHasOrder", true);
        assertThat(markedCode(relationships.lesson().good())).contains("order.addItem");
    }
    private String markedCode(DemoSources.Snippet source) {
        var lines = source.code().split("\n", -1);
        return source.highlights().stream().map(mark -> lines[mark.line() - source.line()]).collect(java.util.stream.Collectors.joining("\n"));
    }
    @Test void comparisonsExposeActualErrorsLostWritesAndPerformanceCosts() {
        assertThat(runner.compare(DemoCase.OSIV).bad().outcome()).isEqualTo("expected-error");
        var pagination = runner.compare(DemoCase.COLLECTION_PAGE);
        assertThat(data(pagination.bad().result())).containsEntry("orders", 1L);
        assertThat(data(pagination.good().result())).containsEntry("orders", 2);
        var fetch = runner.compare(DemoCase.SELECT);
        assertThat(fetch.bad().result().selectCount()).isEqualTo(7);
        assertThat(fetch.good().result().selectCount()).isEqualTo(1);
        var batch = runner.compare(DemoCase.SEQUENCE);
        assertThat(batch.bad().result().jdbcBatchExecutions()).isEqualTo(60);
        assertThat(batch.good().result().jdbcBatchExecutions()).isEqualTo(3);
        var spec = runner.compare(DemoCase.SPEC);
        assertThat((java.util.List<?>) spec.bad().result().data()).hasSize(1);
        assertThat((java.util.List<?>) spec.good().result().data()).isEmpty();
        var readOnly = runner.compare(DemoCase.READONLY);
        assertThat(data(readOnly.bad().result())).containsEntry("dirtyChangePersisted", false);
        assertThat(data(readOnly.good().result())).containsEntry("dirtyChangePersisted", true);
        var nativeSql = runner.compare(DemoCase.NATIVE);
        assertThat((java.util.List<?>) nativeSql.bad().result().data()).hasSize(6);
        assertThat((java.util.List<?>) nativeSql.good().result().data()).isEmpty();
    }
    @Test void fetchStrategiesLoadTheSameRowsWithFewerSelects() {
        var select = runner.run(DemoCase.SELECT);
        var batch = runner.run(DemoCase.BATCH);
        var subselect = runner.run(DemoCase.SUBSELECT);
        var join = runner.run(DemoCase.JOIN_FETCH);
        var graph = runner.run(DemoCase.GRAPH);
        assertThat(select.selectCount()).isEqualTo(7);
        assertThat(batch.selectCount()).isEqualTo(3);
        assertThat(subselect.selectCount()).isEqualTo(2);
        assertThat(join.selectCount()).isEqualTo(1);
        assertThat(graph.selectCount()).isEqualTo(1);
        assertThat(select.data()).isEqualTo(join.data()).isEqualTo(graph.data()).isEqualTo(subselect.data());
        assertThat(data(batch)).containsEntry("items", 18).containsEntry("orders", 6);
    }
    @Test void batchingAndCachingMeasureRealOperations() {
        assertThat(runner.run(DemoCase.SEQUENCE).jdbcBatchExecutions()).isGreaterThanOrEqualTo(3);
        assertThat(runner.run(DemoCase.IDENTITY).jdbcBatchExecutions()).isZero();
        var l1 = runner.run(DemoCase.L1);
        assertThat(data(l1)).containsEntry("sameInstance", true);
        assertThat(l1.selectCount()).isEqualTo(1); // Service receives the real customer ID; no artificial discovery query.
        assertThat(data(runner.run(DemoCase.L2)).get("secondLevelCacheHits")).isEqualTo(1L);
    }
    @Test void transactionOutcomesAreVerifiedAfterCommitOrRollback() {
        assertThat(data(runner.run(DemoCase.REQUIRED))).containsEntry("committedRows", 0L);
        assertThat(data(runner.run(DemoCase.REQUIRES_NEW))).containsEntry("outerCommittedRows", 0L).containsEntry("innerCommittedRows", 1L);
        assertThat(data(runner.run(DemoCase.CHECKED))).containsEntry("committedRows", 1L);
        assertThat(data(runner.run(DemoCase.ROLLBACK_FOR))).containsEntry("committedRows", 0L);
        assertThat(data(runner.run(DemoCase.NESTED_JDBC))).containsEntry("outerCommittedRows", 1).containsEntry("innerCommittedRows", 0);
        assertThat(data(runner.run(DemoCase.READONLY))).containsEntry("dirtyChangePersisted", false).containsEntry("transactionReadOnly", true);
        assertThat(data(runner.run(DemoCase.TIMEOUT))).containsEntry("deadlineEnforcedAtNextQuery", true);
    }
    @Test void cascadesLifecycleAndPaginationHaveTheExpectedEffects() {
        assertThat(data(runner.run(DemoCase.CASCADE_REMOVE))).containsEntry("itemsDeleted", true).containsEntry("sharedTagSurvived", true);
        assertThat(data(runner.run(DemoCase.ORPHAN))).containsEntry("orphanDeleted", true).containsEntry("parentSurvived", true);
        assertThat(data(runner.run(DemoCase.LIFECYCLE))).containsEntry("deleted", true).containsEntry("originalStillDetachedAfterMerge", true);
        var page = runner.run(DemoCase.PAGE); var slice = runner.run(DemoCase.SLICE);
        assertThat(page.sql()).anyMatch(s -> s.toLowerCase().contains("count("));
        assertThat(slice.sql()).noneMatch(s -> s.toLowerCase().contains("count("));
        assertThat(data(runner.run(DemoCase.COLLECTION_PAGE))).containsEntry("orders", 2).containsEntry("items", 6);
        assertThat(runner.run(DemoCase.TABLE).sql()).anyMatch(s -> s.toLowerCase().contains("union all"));
    }
    private void assertFixture() {
        new TransactionTemplate(manager).executeWithoutResult(tx -> {
            assertThat(em.createQuery("select count(o) from DemoOrder o", Long.class).getSingleResult()).isEqualTo(6L);
            assertThat(em.createQuery("select count(i) from DemoItem i", Long.class).getSingleResult()).isEqualTo(18L);
            assertThat(em.createQuery("select count(c) from DemoCustomer c", Long.class).getSingleResult()).isEqualTo(6L);
            assertThat(em.createQuery("select count(a) from DemoAudit a", Long.class).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(p) from NoCascadeParent p", Long.class).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(c) from NoCascadeChild c", Long.class).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(i) from DemoIdentityRow i", Long.class).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(c) from DemoCustomer c where c.name like 'Müşteri %'", Long.class).getSingleResult()).isEqualTo(6L);
        });
    }
    @SuppressWarnings("unchecked") private Map<String, Object> data(DemoRunner.Result result) {
        if (result.data() instanceof Map<?, ?> map) return (Map<String, Object>) map;
        return json.convertValue(result.data(), new tools.jackson.core.type.TypeReference<Map<String, Object>>() {});
    }
}
