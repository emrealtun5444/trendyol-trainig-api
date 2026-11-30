package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoOrder;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

@Profile("demo") @Transactional(readOnly = true)
public interface DemoOrderRepository extends JpaRepository<DemoOrder, Long>, JpaSpecificationExecutor<DemoOrder> {
    List<DemoOrder> findAllByOrderById();
    @Query("""
            select distinct o
            from DemoOrder o
            left join fetch o.items
            order by o.id
            """)
    List<DemoOrder> findAllWithItems();
    @Query("""
            select o
            from DemoOrder o
            left join fetch o.items
            where o.id = :orderId
            """)
    Optional<DemoOrder> findDetailWithItems(Long orderId);
    @Query(value = """
            select status, count(*) as total
            from demo_order
            group by status
            order by status
            """, nativeQuery = true)
    List<StatusTotal> statusTotals();
    @Query(value = """
            select id, status
            from demo_order
            where status = :status
            order by id
            """, nativeQuery = true)
    List<OrderView> findNativeHeadersByStatus(String status);
    interface StatusTotal { String getStatus(); Long getTotal(); }
    @EntityGraph(attributePaths = "items")
    List<DemoOrder> findByStatusInOrderById(List<String> statuses);

    List<OrderView> findProjectedByStatusOrderById(String status);

    @Query("""
            select new com.trendyol.trainingapi.presentation.OrderSummary(
                o.id,
                o.status
            )
            from DemoOrder o
            order by o.id
            """)
    List<OrderSummary> summaries();

    Page<OrderSummary> findSummaryByStatus(String status, Pageable pageable);
    Slice<OrderSummary> findSliceByStatus(String status, Pageable pageable);

    @Query("""
            select o.id
            from DemoOrder o
            order by o.id
            """)
    Page<Long> pageIds(Pageable pageable);

    @Query("""
            select distinct o
            from DemoOrder o
            left join fetch o.items
            where o.id in :ids
            order by o.id
            """)
    List<DemoOrder> fetchItemsByIds(List<Long> ids);
}
