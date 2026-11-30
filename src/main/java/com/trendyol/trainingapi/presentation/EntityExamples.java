package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.*;
import com.trendyol.trainingapi.presentation.model.InheritanceModels.*;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;

@Service @Profile("demo") @RequiredArgsConstructor
public class EntityExamples {
    private final EntityManager em;
    @Transactional
    public Object lifecycle() {
        var customer = new DemoCustomer("Transient", "lifecycle@example.com");
        boolean transientState = customer.getId() == null && !em.contains(customer);
        em.persist(customer);
        boolean managed = em.contains(customer);
        customer.rename("Dirty checking"); // No repository.save necessary.
        em.flush();
        em.detach(customer);
        boolean detached = !em.contains(customer);
        customer.rename("Detached değişiklik");
        var merged = em.merge(customer); // Returns a different, managed instance.
        boolean originalStillDetached = !em.contains(customer);
        boolean mergedManaged = em.contains(merged);
        em.flush();
        em.remove(merged);
        em.flush();
        return Map.of("transient", transientState, "managed", managed, "detached", detached,
                "originalStillDetachedAfterMerge", originalStillDetached, "mergedCopyManaged", mergedManaged,
                "deleted", em.find(DemoCustomer.class, customer.getId()) == null);
    }
    @Transactional
    public Object cascadePersist() {
        var order = newOrder();
        em.persist(order); em.flush();
        return Map.of("orderId", order.getId(), "childGotId", order.getItems().getFirst().getId() != null,
                "addressGotId", order.getAddress().getId() != null);
    }
    @Transactional
    public Object cascadeMerge() {
        var order = newOrder(); em.persist(order); em.flush(); em.clear();
        order.getItems().getFirst(); // Initialized because this object was constructed in memory.
        order.addItem("Detached child", 2);
        var managed = em.merge(order); em.flush();
        return Map.of("originalDetached", !em.contains(order), "copyManaged", em.contains(managed), "itemsAfterMerge", managed.getItems().size());
    }
    @Transactional
    public Object cascadeRemove() {
        var order = em.createQuery("from DemoOrder order by id", DemoOrder.class).setMaxResults(1).getSingleResult();
        var itemIds = order.getItems().stream().map(DemoItem::getId).toList();
        var addressId = order.getAddress().getId();
        var tagId = order.getTags().iterator().next().getId();
        em.remove(order); em.flush(); em.clear();
        return Map.of("itemsDeleted", itemIds.stream().allMatch(id -> em.find(DemoItem.class, id) == null),
                "addressDeleted", em.find(DemoAddress.class, addressId) == null,
                "sharedTagSurvived", em.find(DemoTag.class, tagId) != null);
    }
    @Transactional
    public Object orphanRemoval() {
        var order = em.createQuery("from DemoOrder order by id", DemoOrder.class).setMaxResults(1).getSingleResult();
        var child = order.getItems().removeFirst(); em.flush(); em.clear();
        return Map.of("orphanDeleted", em.find(DemoItem.class, child.getId()) == null,
                "parentSurvived", em.find(DemoOrder.class, order.getId()) != null);
    }
    @Transactional
    public Object cascadeAll() {
        var order = newOrder(); em.persist(order); em.flush();
        var item = order.getItems().getFirst();
        em.detach(order);
        boolean detachedChild = !em.contains(item);
        var managed = em.merge(order); em.flush();
        managed.changeStatus("UNSAVED");
        em.refresh(managed); // ALL also includes REFRESH and DETACH.
        boolean refreshed = "CREATED".equals(managed.getStatus());
        var id = managed.getId(); em.remove(managed); em.flush();
        return Map.of("detachCascaded", detachedChild, "refreshDiscardedChange", refreshed,
                "removed", em.find(DemoOrder.class, id) == null);
    }
    @Transactional(readOnly = true)
    public Object relationships() {
        var order = em.createQuery("from DemoOrder order by id", DemoOrder.class).setMaxResults(1).getSingleResult();
        return Map.of("manyToOneCustomer", order.getCustomer().getName(), "oneToOneAddress", order.getAddress().getCity(),
                "oneToManyItems", order.getItems().size(), "manyToManyTags", order.getTags().stream().map(DemoTag::getName).toList(),
                "owningSide", "DemoItem.order FK sahibidir; addItem iki tarafı birlikte kurar.");
    }
    @Transactional(readOnly = true)
    public Object mappedSuperclass() {
        var payment = em.createQuery("from SinglePayment", SinglePayment.class).getSingleResult();
        return Map.of("inheritedCreatedAt", payment.createdAt.toString(), "baseHasOwnTable", false);
    }
    @Transactional(readOnly = true)
    public Object singleTable() { return payments("SinglePayment", SinglePayment.class); }
    @Transactional(readOnly = true)
    public Object joinedTable() { return payments("JoinedPayment", JoinedPayment.class); }
    @Transactional(readOnly = true)
    public Object tablePerClass() { return payments("TablePayment", TablePayment.class); }
    private <T> Object payments(String name, Class<T> type) {
        return em.createQuery("from " + name, type).getResultList().stream().map(p -> p.getClass().getSimpleName()).toList();
    }
    @Transactional
    public Object sequenceBatch() {
        for (int i = 0; i < 60; i++) {
            em.persist(new DemoCustomer("Batch " + i, "batch" + i + "@example.com"));
            if ((i + 1) % 20 == 0) { em.flush(); em.clear(); }
        }
        return Map.of("insertedRows", 60, "flushEvery", 20, "idStrategy", "SEQUENCE", "note", "SQL sayısı batch round trip sayısı değildir; jdbcBatchExecutions gerçek executeBatch sayısıdır.");
    }
    @Transactional
    public Object identityInsert() {
        for (int i = 0; i < 20; i++) em.persist(new DemoIdentityRow("Identity " + i));
        em.flush();
        return Map.of("insertedRows", 20, "idStrategy", "IDENTITY", "note", "Hibernate IDENTITY kimliğini almak için INSERT'i hemen çalıştırır, insert batching devre dışı kalır.");
    }
    @Transactional(readOnly = true)
    public Object indexes() {
        var prefix = em.createNativeQuery("""
                EXPLAIN
                SELECT *
                FROM demo_order
                WHERE customer_id = 1
                  AND status = 'CREATED'
                """).getResultList();
        var statusOnly = em.createNativeQuery("""
                EXPLAIN
                SELECT *
                FROM demo_order
                WHERE status = 'CREATED'
                """).getResultList();
        return Map.of("compositeIndex", "(customer_id, status)", "prefixPlan", prefix, "statusOnlyPlan", statusOnly,
                "note", "Plan seçimi veri miktarına ve seçiciliğe bağlıdır. H2 planı PostgreSQL performans ölçümü değildir.");
    }
    private DemoOrder newOrder() {
        var customer = em.createQuery("from DemoCustomer order by id", DemoCustomer.class).setMaxResults(1).getSingleResult();
        var order = new DemoOrder(customer, "CREATED", "Ankara"); order.addItem("Cascade child", 1); return order;
    }
}
