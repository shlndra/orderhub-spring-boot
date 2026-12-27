package com.shailender.orderhub.order;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    /** Loads the items and products in one query instead of one query per item. */
    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<CustomerOrder> findWithItemsById(Long id);

    /** Locks the order, so two cancel requests cannot both return the stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findForUpdate(@Param("id") Long id);

    Page<CustomerOrder> findByStatus(OrderStatus status, Pageable pageable);
}
