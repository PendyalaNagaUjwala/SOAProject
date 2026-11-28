package com.klu.soa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

import com.klu.soa.entity.Order;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByCustomerEmailOrderByOrderDateDesc(String customerEmail);
    Optional<Order> findByIdAndCustomerEmail(Long id, String customerEmail);
    Optional<Order> findByCustomerEmailAndClientRequestKey(String customerEmail, String clientRequestKey);
}
