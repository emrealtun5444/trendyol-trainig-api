package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoProduct;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

@Profile("demo")
public interface DemoProductRepository extends JpaRepository<DemoProduct, Long> {}
