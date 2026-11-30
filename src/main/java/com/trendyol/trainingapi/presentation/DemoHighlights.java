package com.trendyol.trainingapi.presentation;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.*;

/** Explicit teaching focus, not a textual diff: identical APIs can be wrong in one transaction context and correct in another. */
@Component @Profile("demo")
public class DemoHighlights {
    public DemoSources.Snippet repository(DemoSources.Snippet source, String reason, String anchor) {
        return focus(source, reason, anchor);
    }
    public DemoSources.Snippet method(DemoSources.Snippet source, String reason) {
        String[] anchors = switch (source.method()) {
            case "orderDetailWithoutTransaction" -> new String[]{"return OrderCard.from(order)"};
            case "orderDetail" -> new String[]{"@Transactional(readOnly = true)", "return OrderCard.from(order)"};
            case "orderHeadersWithEagerMapping" -> new String[]{"eagerOrders.findAllByOrderById()"};
            case "orderListWithoutFetchPlan" -> new String[]{"repository.findAllByOrderById()", ".map(OrderCard::from)"};
            case "orderListWithBatch" -> new String[]{"batches.findAllByOrderById()"};
            case "orderListWithSubselect" -> new String[]{"subselects.findAllByOrderById()"};
            case "orderListWithItems" -> new String[]{"repository.findAllWithItems()"};
            case "orderDetailWithFetchPlan" -> new String[]{"@Transactional(readOnly = true)", "repository.findDetailWithItems(orderId)"};
            case "orderListUsingEntityGraph" -> new String[]{"findByStatusInOrderById"};
            case "customerWithSecondarySelect" -> new String[]{"repository.findById(orderId)", "order.getCustomer().getName()"};
            case "orderCustomerHeader" -> new String[]{"joinedOrders.findById(orderId)"};
            case "fullEntitiesForProjection", "fullEntitiesForRecord" -> new String[]{"repository.findAllByOrderById()"};
            case "interfaceProjection" -> new String[]{"findProjectedByStatusOrderById"};
            case "recordProjection" -> new String[]{"repository.summaries()"};
            case "inMemoryPagination" -> new String[]{"all.subList(0, 2)"};
            case "page" -> new String[]{"repository.findSummaryByStatus"};
            case "slice" -> new String[]{"repository.findSliceByStatus"};
            case "paginateCollectionFetch" -> new String[]{"limit 2"};
            case "collectionPage" -> new String[]{"repository.pageIds", "repository.fetchItemsByIds"};
            case "overwriteSpecification" -> new String[]{"^spec ="};
            case "composeSpecifications" -> new String[]{"created.and(email)"};
            case "concatenateNativeInput" -> new String[]{".formatted(status)"};
            case "bindNativeInput" -> new String[]{"repository.findNativeHeadersByStatus(status)"};
            case "persistWithoutCascade" -> new String[]{"em.persist(parent)"};
            case "cascadePersist" -> new String[]{"em.persist(order)"};
            case "mergeWithoutCascade" -> new String[]{"em.merge(parent)"};
            case "cascadeMerge" -> new String[]{"em.merge(order)"};
            case "removeWithoutCascade" -> new String[]{"em.remove(parent)"};
            case "cascadeRemove" -> new String[]{"em.remove(order)"};
            case "deleteSharedTag" -> new String[]{"em.remove(tag)"};
            case "cascadeAll" -> new String[]{"em.detach(order)", "em.refresh(managed)", "em.remove(managed)"};
            case "unlinkWithoutOrphanRemoval" -> new String[]{"parent.getChildren().clear()"};
            case "orphanRemoval" -> new String[]{"order.getItems().removeFirst()"};
            case "updateOnlyInverseSide" -> new String[]{"new DemoItem(null", "order.getItems().add(item)"};
            case "updateBothRelationshipSides" -> new String[]{"order.addItem"};
            case "queryMappedSuperclass" -> new String[]{"from Audited"};
            case "mappedSuperclass" -> new String[]{"from SinglePayment"};
            case "assumeSingleTableHasSubclassTable" -> new String[]{"demo_single_card_payment"};
            case "singleTable" -> new String[]{"payments(\"SinglePayment\""};
            case "readOnlyJoinedSubclassTable" -> new String[]{"select id, card_last_four"};
            case "readJoinedHierarchy" -> new String[]{"from JoinedPayment", "p.amount"};
            case "readOnlyTablePerClassBase" -> new String[]{"from demo_table_payment"};
            case "tablePerClass" -> new String[]{"payments(\"TablePayment\""};
            case "mutateDetachedEntity" -> new String[]{"em.detach(customer)"};
            case "lifecycle" -> new String[]{"em.merge(customer)"};
            case "flushEveryInsert" -> new String[]{"em.flush();"};
            case "sequenceBatch" -> new String[]{"(i + 1) % 20 == 0"};
            case "identityInsert" -> new String[]{"new DemoIdentityRow"};
            case "sequenceInsteadOfIdentity" -> new String[]{"new DemoCustomer"};
            case "readTwiceWithoutServiceTransaction" -> new String[]{"var second = customers.findById"};
            case "readTwice" -> new String[]{"@Transactional(readOnly = true)", "var second = customers.findById"};
            case "evictBeforeEveryRead" -> new String[]{"reader.productDetailsWithForcedRefresh"};
            case "secondLevelCache" -> new String[]{"reader.productDetails"};
            case "functionOnIndexedColumn" -> new String[]{"CAST(customer_id AS VARCHAR)"};
            case "indexPrefixPredicate" -> new String[]{"WHERE customer_id = 1"};
            case "required" -> new String[]{"flows.requiredAndFail(token)"};
            case "requiresNew" -> new String[]{"flows.independentAuditAndFail(token)"};
            case "supportsCannotStartWriteTransaction" -> new String[]{"steps.supports()", "em.persist"};
            case "supports" -> new String[]{"flows.supportsWithinTransaction()"};
            case "writeWhileTransactionSuspended" -> new String[]{"flows.nonTransactionalWriteAndFail(token)"};
            case "notSupported" -> new String[]{"flows.notSupportedWithinTransaction()"};
            case "mandatoryWithoutTransaction" -> new String[]{"steps.mandatory()"};
            case "mandatoryWithTransaction" -> new String[]{"flows.mandatoryWithinTransaction()"};
            case "neverInsideTransaction" -> new String[]{"flows.neverWithinTransaction()"};
            case "neverOutsideTransaction" -> new String[]{"steps.never()"};
            case "nestedJpa" -> new String[]{"flows.nestedJpaWithinTransaction()"};
            case "nestedJdbc" -> new String[]{"nestedService.completeOuterAfterInnerFailure(token)"};
            case "readOnly" -> new String[]{"@Transactional(readOnly = true)", "customer.rename"};
            case "readWrite" -> new String[]{"@Transactional", "customer.rename(newName)"};
            case "timeoutDoesNotInterruptJava" -> new String[]{"Thread.sleep(1200)"};
            case "timeout" -> new String[]{"steps.timeout()"};
            case "checkedDefault" -> new String[]{"checked(false)"};
            case "rollbackFor" -> new String[]{"checked(true)"};
            default -> throw new IllegalStateException("No teaching focus for " + source.file() + ":" + source.method());
        };
        return focus(source, reason, anchors);
    }
    public DemoEntityDesigns.Description entities(DemoCase demo, DemoEntityDesigns.Description designs) {
        return new DemoEntityDesigns.Description(designs.explanation(), designs.sameMapping(),
                designs.bad().stream().map(d -> entity(demo, d)).toList(), designs.good().stream().map(d -> entity(demo, d)).toList());
    }
    private DemoEntityDesigns.Design entity(DemoCase demo, DemoEntityDesigns.Design design) {
        String[] anchors = switch (design.title()) {
            case "NoCascadeParent" -> new String[]{"@OneToMany"};
            case "BatchOrder" -> new String[]{"@BatchSize(size = 3)"};
            case "SubselectOrder" -> new String[]{"@Fetch(FetchMode.SUBSELECT)"};
            case "JoinOrder" -> new String[]{"@Fetch(FetchMode.JOIN)"};
            case "EagerOrder" -> new String[]{"fetch = FetchType.EAGER"};
            case "DemoIdentityRow" -> demo == DemoCase.IDENTITY ? new String[]{"GenerationType.IDENTITY"} : new String[]{};
            case "DemoCustomer" -> switch (demo) {
                case IDENTITY, SEQUENCE -> new String[]{"GenerationType.SEQUENCE"};
                case SPEC -> new String[]{"private String email"};
                default -> new String[]{};
            };
            case "DemoProduct" -> new String[]{"@Cacheable", "CacheConcurrencyStrategy.READ_WRITE"};
            case "DemoItem" -> demo == DemoCase.RELATIONSHIPS ? new String[]{"@JoinColumn(name = \"order_id\")", "private DemoOrder order"} : new String[]{};
            case "Audited" -> new String[]{"@MappedSuperclass"};
            case "SinglePayment" -> new String[]{demo == DemoCase.MAPPED ? "@Entity" : "InheritanceType.SINGLE_TABLE"};
            case "SingleCardPayment" -> new String[]{"@DiscriminatorValue"};
            case "JoinedPayment" -> new String[]{"InheritanceType.JOINED"};
            case "TablePayment" -> new String[]{"InheritanceType.TABLE_PER_CLASS"};
            case "DemoOrder" -> switch (demo) {
                case LAZY, SELECT, BATCH, SUBSELECT, JOIN_FETCH, GRAPH, OSIV -> new String[]{"@OneToMany", "@Fetch(FetchMode.SELECT)"};
                case EAGER, CASCADE_PERSIST, CASCADE_MERGE, CASCADE_REMOVE, ORPHAN -> new String[]{"@OneToMany"};
                case CASCADE_ALL -> new String[]{"@OneToMany", "@ManyToMany(cascade"};
                case JOIN_MAPPING, SPEC -> new String[]{"@ManyToOne(fetch = FetchType.LAZY"};
                case RELATIONSHIPS -> new String[]{"@OneToMany", "items.add(new DemoItem(this"};
                case INDEX -> new String[]{"@Index("};
                default -> new String[]{};
            };
            default -> new String[]{};
        };
        return new DemoEntityDesigns.Design(design.title(), design.effect(), focus(design.source(), design.effect(), anchors));
    }
    private DemoSources.Snippet focus(DemoSources.Snippet source, String reason, String... anchors) {
        var lines = source.code().split("\\n", -1);
        var marks = new TreeMap<Integer, DemoSources.Highlight>();
        for (String anchor : anchors) {
            boolean found = false;
            for (int i = 0; i < lines.length; i++) {
                boolean matches = anchor.startsWith("^") ? lines[i].stripLeading().startsWith(anchor.substring(1)) : lines[i].contains(anchor);
                if (matches) { found = true; marks.put(source.line() + i, new DemoSources.Highlight(source.line() + i, reason)); }
            }
            if (!found) throw new IllegalStateException("Teaching focus missing: " + source.file() + ":" + source.method() + " → " + anchor);
        }
        return new DemoSources.Snippet(source.file(), source.method(), source.line(), source.code(), List.copyOf(marks.values()));
    }
}
