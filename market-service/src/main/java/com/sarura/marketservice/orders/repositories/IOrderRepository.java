package com.sarura.marketservice.orders.repositories;

import com.sarura.marketservice.orders.entities.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface IOrderRepository extends JpaRepository<Order, UUID> {
    Page<Order> findByBuyerEmail(String buyerEmail, Pageable pageable);
    Page<Order> findByFarmerId(UUID farmerId, Pageable pageable);
}
