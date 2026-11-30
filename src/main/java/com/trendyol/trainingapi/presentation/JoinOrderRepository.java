package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.FetchViews.JoinOrder;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

@Profile("demo")
public interface JoinOrderRepository extends JpaRepository<JoinOrder, Long> {}
