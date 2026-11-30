package com.trendyol.trainingapi.presentation;

import org.springframework.boot.CommandLineRunner;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration @Profile("demo")
public class DemoConfiguration {
    @Bean @Primary PlatformTransactionManager transactionManager(jakarta.persistence.EntityManagerFactory factory) {
        return new org.springframework.orm.jpa.JpaTransactionManager(factory);
    }
    @Bean PlatformTransactionManager demoJdbcTransactionManager(javax.sql.DataSource dataSource) {
        return new org.springframework.jdbc.datasource.DataSourceTransactionManager(dataSource);
    }
    @Bean CacheManager demoCacheManager() { return new ConcurrentMapCacheManager(); }
    @Bean CommandLineRunner seedPresentation(DemoSeeder seeder) {
        return args -> seeder.seed();
    }
}
