package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;

@Service @Profile("demo") @RequiredArgsConstructor
public class CustomerReadService {
    private final DemoCustomerRepository customers;
    @Transactional(readOnly = true)
    public Map<String, Object> readTwice(Long customerId) {
        var first = customers.findById(customerId).orElseThrow();
        var second = customers.findById(customerId).orElseThrow();
        return Map.of("sameInstance", first == second, "findCalls", 2, "customerName", first.getName());
    }
    public Map<String, Object> readTwiceWithoutServiceTransaction(Long customerId) {
        var first = customers.findById(customerId).orElseThrow();
        var second = customers.findById(customerId).orElseThrow();
        // Each repository call opened and closed its own persistence context.
        return Map.of("sameInstance", first == second, "findCalls", 2, "customerName", first.getName());
    }
}
