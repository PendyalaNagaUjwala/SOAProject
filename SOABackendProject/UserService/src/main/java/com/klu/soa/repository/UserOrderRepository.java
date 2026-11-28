package com.klu.soa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.klu.soa.entity.UserOrder;

public interface UserOrderRepository extends JpaRepository<UserOrder, Long> {
    List<UserOrder> findByUserIdOrderByOrderDateDesc(Long userId);
    Optional<UserOrder> findByUserIdAndOrderId(Long userId, Long orderId);
    Optional<UserOrder> findByOrderId(Long orderId);
}