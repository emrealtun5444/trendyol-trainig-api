package com.trendyol.trainingapi.presentation;

import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

/** Test operations cross a Spring proxy, so their transaction boundaries use annotations too. */
public class DemoFixtureAssertions {
    private final EntityManager em;
    public DemoFixtureAssertions(EntityManager em) { this.em = em; }

    @Transactional
    public void verifyOrderUpdateAndRestore() {
        assertThat(em.createQuery("select count(o) from OrderEntity o", Long.class).getSingleResult()).isEqualTo(1L);
        var order = em.find(com.trendyol.trainingapi.infrastracture.persistence.entity.OrderEntity.class, 1L);
        assertThat(order.getStatus()).isEqualTo(com.trendyol.trainingapi.infrastracture.persistence.entity.enm.Status.SHIPPED);
        order.changeStatus(com.trendyol.trainingapi.infrastracture.persistence.entity.enm.Status.CREATED);
    }

    @Transactional(readOnly = true)
    public void verifyPresentationFixture() {
        assertThat(em.createQuery("select count(o) from DemoOrder o", Long.class).getSingleResult()).isEqualTo(6L);
        assertThat(em.createQuery("select count(i) from DemoItem i", Long.class).getSingleResult()).isEqualTo(18L);
        assertThat(em.createQuery("select count(c) from DemoCustomer c", Long.class).getSingleResult()).isEqualTo(6L);
        assertThat(em.createQuery("select count(a) from DemoAudit a", Long.class).getSingleResult()).isZero();
        assertThat(em.createQuery("select count(p) from NoCascadeParent p", Long.class).getSingleResult()).isZero();
        assertThat(em.createQuery("select count(c) from NoCascadeChild c", Long.class).getSingleResult()).isZero();
        assertThat(em.createQuery("select count(i) from DemoIdentityRow i", Long.class).getSingleResult()).isZero();
        assertThat(em.createQuery("select count(c) from DemoCustomer c where c.name like 'Müşteri %'", Long.class).getSingleResult()).isEqualTo(6L);
    }
}
