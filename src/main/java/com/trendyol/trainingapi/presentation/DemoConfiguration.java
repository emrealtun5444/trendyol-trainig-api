package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.*;
import com.trendyol.trainingapi.presentation.model.InheritanceModels.*;
import jakarta.persistence.EntityManager;
import org.springframework.boot.CommandLineRunner;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration @Profile("demo")
public class DemoConfiguration {
    @Bean @Primary PlatformTransactionManager transactionManager(jakarta.persistence.EntityManagerFactory factory) {
        return new org.springframework.orm.jpa.JpaTransactionManager(factory);
    }
    @Bean PlatformTransactionManager demoJdbcTransactionManager(javax.sql.DataSource dataSource) {
        return new org.springframework.jdbc.datasource.DataSourceTransactionManager(dataSource);
    }
    @Bean CacheManager demoCacheManager() { return new ConcurrentMapCacheManager(); }
    @Bean CommandLineRunner seedPresentation(EntityManager em, PlatformTransactionManager manager, DemoFixtureIds ids) {
        return args -> new TransactionTemplate(manager).executeWithoutResult(tx -> {
            var tag = new DemoTag("Sunum");
            em.persist(tag);
            for (int i = 1; i <= 6; i++) {
                var customer = new DemoCustomer("Müşteri " + i, "customer" + i + "@example.com");
                em.persist(customer);
                var order = new DemoOrder(customer, i % 2 == 0 ? "SHIPPED" : "CREATED", "İstanbul");
                for (int j = 1; j <= 3; j++) order.addItem("Ürün " + i + "." + j, j);
                order.getTags().add(tag);
                em.persist(order);
                if (i == 1) { ids.setOrderId(order.getId()); ids.setCustomerId(customer.getId()); }
            }
            var product = new DemoProduct("Cache örneği"); em.persist(product); ids.setProductId(product.getId());
            var single = new SingleCardPayment(); single.amount = 100; single.cardLastFour = "1234"; em.persist(single);
            var joined = new JoinedCardPayment(); joined.amount = 200; joined.cardLastFour = "5678"; em.persist(joined);
            var table = new TableCardPayment(); table.amount = 300; table.cardLastFour = "9012"; em.persist(table);
            seedOriginalApi(em);
        });
    }
    private void seedOriginalApi(EntityManager em) {
        var user = com.trendyol.trainingapi.infrastracture.persistence.entity.UserEntity.builder()
                .userName("ealtun").nameSurname("Emre Altun").email("emre@example.com").build();
        em.persist(user);
        var order = com.trendyol.trainingapi.infrastracture.persistence.entity.OrderEntity.builder()
                .user(user).status(com.trendyol.trainingapi.infrastracture.persistence.entity.enm.Status.CREATED)
                .fulfilmentAddress(com.trendyol.trainingapi.infrastracture.persistence.entity.FulfilmentAddressEntity.builder().address("İstanbul").build()).build();
        order.getOrderItems().add(com.trendyol.trainingapi.infrastracture.persistence.entity.OrderItemEntity.builder()
                .order(order).category(com.trendyol.trainingapi.infrastracture.persistence.entity.enm.Category.ELECTRONIC)
                .productCode("DEMO-1").productName("Sunum ürünü").quantity(1).price(new java.math.BigDecimal("100.00")).build());
        em.persist(order);
    }
}
