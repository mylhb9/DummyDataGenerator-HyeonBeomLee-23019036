package com.ssemi.dummygenerator.repository;

import com.ssemi.dummygenerator.model.Order;

import java.util.List;

public interface OrderRepository {
    List<Order> findAll();
    Order save(Order order);
    List<Order> saveAll(List<Order> orders);
    void deleteAll();
    List<Order> findBySampleId(String sampleId);
}
