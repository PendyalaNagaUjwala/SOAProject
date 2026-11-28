package com.klu.soa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klu.soa.entity.Order;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
}
