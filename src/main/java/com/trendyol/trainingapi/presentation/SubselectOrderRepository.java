package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.FetchViews.SubselectOrder;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Profile("demo") @Transactional(readOnly = true)
public interface SubselectOrderRepository extends JpaRepository<SubselectOrder, Long> {
    List<SubselectOrder> findAllByOrderById();
}
