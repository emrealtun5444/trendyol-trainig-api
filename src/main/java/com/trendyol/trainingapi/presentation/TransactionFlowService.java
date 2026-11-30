package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Map;

/** Outer service boundaries are annotations too. Child calls cross a separate Spring bean's proxy. */
@Service @Profile("demo") @RequiredArgsConstructor
public class TransactionFlowService {
    private final TransactionSteps steps;

    @Transactional(propagation = Propagation.REQUIRED)
    public void requiredAndFail(String label) {
        steps.required(label);
        throw new OrderProcessingException();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void independentAuditAndFail(String token) {
        steps.required(token + "-outer");
        steps.requiresNew(token + "-inner");
        throw new OrderProcessingException();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public boolean supportsWithinTransaction() {
        return steps.supports();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public Map<String, Boolean> notSupportedWithinTransaction() {
        boolean before = TransactionSynchronizationManager.isActualTransactionActive();
        boolean suspended = steps.notSupported();
        boolean after = TransactionSynchronizationManager.isActualTransactionActive();
        return Map.of("before", before, "insideNotSupported", suspended, "after", after);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public boolean mandatoryWithinTransaction() {
        return steps.mandatory();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public boolean neverWithinTransaction() {
        return steps.never();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void nestedJpaWithinTransaction() {
        steps.nestedJpa();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void nonTransactionalWriteAndFail(String token) {
        steps.writeWithoutTransaction(token);
        throw new OrderProcessingException();
    }

    public static class OrderProcessingException extends RuntimeException {}
}
