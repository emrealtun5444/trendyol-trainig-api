package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoAudit;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Map;

/** A separate bean is essential: calls pass through Spring's transactional proxy. */
@Service @Profile("demo") @RequiredArgsConstructor
public class TransactionSteps {
    private final DemoAuditRepository audits;
    private final DemoCustomerRepository customers;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Transactional(propagation = Propagation.REQUIRED)
    public void required(String label) { audits.saveAndFlush(new DemoAudit(label)); }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requiresNew(String label) { audits.saveAndFlush(new DemoAudit(label)); }
    @Transactional(propagation = Propagation.SUPPORTS)
    public boolean supports() { return TransactionSynchronizationManager.isActualTransactionActive(); }
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean notSupported() { return TransactionSynchronizationManager.isActualTransactionActive(); }
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void writeWithoutTransaction(String label) {
        String sql = """
                insert into demo_identity_row (name)
                values (?)
                """;
        SqlTrace.recordJdbc(sql);
        jdbc.update(sql, label); // Autocommit: an outer rollback cannot undo this write.
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean mandatory() { return TransactionSynchronizationManager.isActualTransactionActive(); }
    @Transactional(propagation = Propagation.NEVER)
    public boolean never() { return TransactionSynchronizationManager.isActualTransactionActive(); }
    @Transactional(propagation = Propagation.NESTED)
    public void nestedJpa() { audits.save(new DemoAudit("nested")); }
    @Transactional
    public void defaultChecked(String label) throws DemoCheckedException {
        audits.saveAndFlush(new DemoAudit(label));
        throw new DemoCheckedException(); // Checked exceptions commit by default.
    }
    @Transactional(rollbackFor = DemoCheckedException.class)
    public void rollbackChecked(String label) throws DemoCheckedException {
        audits.saveAndFlush(new DemoAudit(label));
        throw new DemoCheckedException();
    }
    @Transactional(readOnly = true)
    public Object readOnly(Long customerId) {
        var customer = customers.findById(customerId).orElseThrow();
        var original = customer.getName();
        customer.rename("Read-only mutation");
        return Map.of("transactionReadOnly", TransactionSynchronizationManager.isCurrentTransactionReadOnly(),
                "dirtyChangePersisted", !original.equals(customers.storedName(customerId)),
                "note", "Hibernate readOnly dirty checking optimizasyonudur; DB/driver desteği olmadan yazma yasağı değildir.");
    }
    @Transactional(timeout = 1)
    public void timeout() {
        customers.count();
        try { Thread.sleep(1200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
        // The next DB access checks the deadline. Timeout isn't an automatic thread interruption.
        customers.count();
    }
    public static class DemoCheckedException extends Exception {}
    @Transactional
    public Object readWrite(Long customerId, String newName) {
        var customer = customers.findById(customerId).orElseThrow();
        customer.rename(newName); // Managed entity: no extra save() or manual initialization.
        return Map.of("dirtyChangePersisted", newName.equals(customers.storedName(customerId)), "requiresRepositorySave", false);
    }
    @Transactional(timeout = 1)
    public Object timeoutDoesNotInterruptJava() {
        try { Thread.sleep(1200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
        // No subsequent DB access: Spring doesn't interrupt this sleeping Java thread at one second.
        return Map.of("javaCompletedAfterDeadline", true, "timeoutSeconds", 1);
    }
}
