package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.*;
import com.trendyol.trainingapi.presentation.model.InheritanceModels.*;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

/** Intentionally incorrect usages. DemoRunner rolls them back and checks expected exception types. */
@Service @Profile("demo") @RequiredArgsConstructor
public class PitfallExamples {
    private final EntityManager em;
    private final DemoOrderRepository repository;

    public OrderCard orderDetailWithoutTransaction(Long orderId) {
        var order = repository.findById(orderId).orElseThrow();
        // No service transaction: repository.findById has already closed its transaction.
        // With open-in-view=false, mapping the lazy items here throws LazyInitializationException.
        return OrderCard.from(order);
    }
    @Transactional(readOnly = true)
    public Object customerWithSecondarySelect(Long orderId) {
        var order = repository.findById(orderId).orElseThrow();
        return Map.of("customer", order.getCustomer().getName()); // Separate SELECT for the customer.
    }

    @Transactional(readOnly = true)
    public Object fullEntitiesForProjection() {
        var orders = repository.findAllByOrderById().stream().filter(order -> "CREATED".equals(order.getStatus())).toList();
        // Only two values are used, but all mapped order columns were fetched.
        return orders.stream().map(o -> new OrderSummary(o.getId(), o.getStatus())).toList();
    }
    @Transactional(readOnly = true)
    public Object fullEntitiesForRecord() {
        return repository.findAllByOrderById().stream()
                .map(o -> new OrderSummary(o.getId(), o.getStatus())).toList();
    }
    @Transactional(readOnly = true)
    public Object inMemoryPagination() {
        var all = repository.findAllByOrderById().stream().filter(order -> "CREATED".equals(order.getStatus())).toList();
        // All three rows enter memory before selecting the first two.
        return Map.of("loadedRows", all.size(), "content", all.subList(0, 2).stream()
                .map(o -> new OrderSummary(o.getId(), o.getStatus())).toList());
    }
    @SuppressWarnings("unchecked")
    @Transactional(readOnly = true)
    public Object paginateCollectionFetch() {
        // LIMIT is applied to joined rows, not parent orders. Two rows belong to ONE order.
        java.util.List<Object[]> rows = em.createNativeQuery("""
                select o.id, i.id
                from demo_order o
                left join demo_item i on i.order_id = o.id
                order by o.id, i.id
                limit 2
                """, Object[].class)
                .getResultList();
        return Map.of("joinedRows", rows.size(), "orders", rows.stream().map(row -> row[0]).distinct().count());
    }
    @Transactional(readOnly = true)
    public Object overwriteSpecification() {
        Specification<DemoOrder> spec = (root, query, cb) -> cb.equal(root.get("status"), "CREATED");
        // BUG: assignment discards the status predicate.
        spec = (root, query, cb) -> cb.equal(root.join("customer").get("email"), "customer2@example.com");
        return repository.findAll(spec, Sort.by("id")).stream().map(o -> new OrderSummary(o.getId(), o.getStatus())).toList();
    }
    @Transactional(readOnly = true)
    public Object composeSpecifications() {
        Specification<DemoOrder> created = (root, query, cb) -> cb.equal(root.get("status"), "CREATED");
        Specification<DemoOrder> email = (root, query, cb) -> cb.equal(root.join("customer").get("email"), "customer2@example.com");
        // Customer 2 has a SHIPPED order, so the correct AND returns no rows.
        return repository.findAll(created.and(email), Sort.by("id")).stream().map(o -> new OrderSummary(o.getId(), o.getStatus())).toList();
    }
    @Transactional(readOnly = true)
    public Object concatenateNativeInput() {
        String status = "' OR 1=1 --"; // Fixed demonstration input; no external input is accepted here.
        String sql = """
                select id, status
                from demo_order
                where status = '%s'
                """.formatted(status); // String interpolation is not a bind parameter.
        return em.createNativeQuery(sql, Object[].class).getResultList();
    }
    @Transactional(readOnly = true)
    public Object bindNativeInput() {
        String status = "' OR 1=1 --";
        return repository.findNativeHeadersByStatus(status).stream()
                .map(header -> new OrderSummary(header.getId(), header.getStatus())).toList();
    }
    @Transactional
    public Object persistWithoutCascade() {
        var parent = new NoCascadeParent();
        parent.getChildren().add(new NoCascadeChild("Unsaved child"));
        em.persist(parent);
        em.flush(); // A transient child cannot be linked without persist/cascade.
        return Map.of("childSaved", parent.getChildren().getFirst().getId() != null);
    }
    @Transactional
    public Object mergeWithoutCascade() {
        var child = new NoCascadeChild("Original"); em.persist(child);
        var parent = new NoCascadeParent(); parent.getChildren().add(child); em.persist(parent); em.flush();
        em.clear();
        child.rename("Detached change");
        em.merge(parent); em.flush(); em.clear();
        return Map.of("detachedChildChangePersisted", "Detached change".equals(em.find(NoCascadeChild.class, child.getId()).getName()));
    }
    @Transactional
    public Object removeWithoutCascade() {
        var child = new NoCascadeChild("Surviving child"); em.persist(child);
        var parent = new NoCascadeParent(); parent.getChildren().add(child); em.persist(parent); em.flush();
        em.remove(parent); em.flush(); em.clear();
        return Map.of("parentDeleted", em.find(NoCascadeParent.class, parent.getId()) == null,
                "childDeleted", em.find(NoCascadeChild.class, child.getId()) == null);
    }
    @Transactional
    public Object deleteSharedTag() {
        var tag = em.createQuery("from DemoTag", DemoTag.class).getSingleResult();
        // All six orders share this tag. Removing it is NOT the same as unlinking one order.
        em.remove(tag); em.flush();
        return Map.of("sharedTagDeleted", true);
    }
    @Transactional
    public Object unlinkWithoutOrphanRemoval() {
        var child = new NoCascadeChild("Orphan"); em.persist(child);
        var parent = new NoCascadeParent(); parent.getChildren().add(child); em.persist(parent); em.flush();
        parent.getChildren().clear(); em.flush(); em.clear();
        return Map.of("childDeleted", em.find(NoCascadeChild.class, child.getId()) == null);
    }
    @Transactional
    public Object updateOnlyInverseSide() {
        var customer = em.createQuery("from DemoCustomer order by id", DemoCustomer.class).setMaxResults(1).getSingleResult();
        var order = new DemoOrder(customer, "CREATED", "Ankara");
        var item = new DemoItem(null, "Unlinked child", 1);
        order.getItems().add(item); // BUG: DemoItem.order owns the FK, but stays null.
        em.persist(order); em.flush(); em.clear();
        return Map.of("itemsAfterReload", em.find(DemoOrder.class, order.getId()).getItems().size(),
                "childHasOrder", em.find(DemoItem.class, item.getId()).getOrder() != null);
    }
    @Transactional(readOnly = true)
    public Object queryMappedSuperclass() {
        // Audited shares columns; it is not a queryable entity.
        return em.createQuery("from Audited").getResultList();
    }
    @Transactional
    public Object updateBothRelationshipSides() {
        var customer = em.createQuery("from DemoCustomer order by id", DemoCustomer.class).setMaxResults(1).getSingleResult();
        var order = new DemoOrder(customer, "CREATED", "Ankara");
        order.addItem("Linked child", 1); // Sets the inverse collection AND the owning-side order FK.
        em.persist(order); em.flush();
        var itemId = order.getItems().getFirst().getId();
        em.clear();
        return Map.of("itemsAfterReload", em.find(DemoOrder.class, order.getId()).getItems().size(),
                "childHasOrder", em.find(DemoItem.class, itemId).getOrder() != null);
    }
    @Transactional(readOnly = true)
    public Object assumeSingleTableHasSubclassTable() {
        return em.createNativeQuery("""
                select *
                from demo_single_card_payment
                """, Object[].class).getResultList();
    }
    @Transactional(readOnly = true)
    public Object readOnlyJoinedSubclassTable() {
        // The base amount column is absent from the subclass table.
        return em.createNativeQuery("""
                select id, card_last_four
                from demo_joined_card
                """, Object[].class).getResultList();
    }
    @Transactional(readOnly = true)
    public Object readJoinedHierarchy() {
        return em.createQuery("from JoinedPayment", JoinedPayment.class).getResultList().stream()
                .map(p -> Map.of("id", p.id, "amount", p.amount, "type", p.getClass().getSimpleName())).toList();
    }
    @Transactional(readOnly = true)
    public Object readOnlyTablePerClassBase() {
        // Concrete subclass rows live in their own table and are missed by this SQL.
        return em.createNativeQuery("""
                select id, amount
                from demo_table_payment
                """, Object[].class).getResultList();
    }
    @Transactional
    public Object mutateDetachedEntity() {
        var customer = em.createQuery("from DemoCustomer order by id", DemoCustomer.class).setMaxResults(1).getSingleResult();
        String original = customer.getName();
        em.detach(customer); customer.rename("Detached mutation"); em.flush();
        return Map.of("changePersisted", !original.equals(em.find(DemoCustomer.class, customer.getId()).getName()));
    }
    @Transactional
    public Object flushEveryInsert() {
        for (int i = 0; i < 60; i++) {
            em.persist(new DemoCustomer("Unbatched " + i, "unbatched" + i + "@example.com"));
            em.flush(); // Each flush breaks the group into a single-row JDBC batch.
        }
        return Map.of("insertedRows", 60, "flushEvery", 1);
    }
    @Transactional
    public Object sequenceInsteadOfIdentity() {
        for (int i = 0; i < 20; i++) em.persist(new DemoCustomer("Sequence " + i, "seq" + i + "@example.com"));
        em.flush();
        return Map.of("insertedRows", 20, "idStrategy", "SEQUENCE");
    }
    @Transactional(readOnly = true)
    public Object functionOnIndexedColumn() {
        return em.createNativeQuery("""
                EXPLAIN
                SELECT *
                FROM demo_order
                WHERE CAST(customer_id AS VARCHAR) = '1'
                  AND status = 'CREATED'
                """).getResultList();
    }
    @Transactional(readOnly = true)
    public Object indexPrefixPredicate() {
        return em.createNativeQuery("""
                EXPLAIN
                SELECT *
                FROM demo_order
                WHERE customer_id = 1
                  AND status = 'CREATED'
                """).getResultList();
    }
}
