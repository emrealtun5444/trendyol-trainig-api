package com.trendyol.trainingapi.presentation;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.function.Supplier;

/** Infrastructure for repeatable write demonstrations: a runtime exception rolls back the fixture. */
@Service @Profile("demo")
public class DemoRollbackSandbox {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void execute(Supplier<Object> action) {
        throw new CompletedDemo(action.get());
    }

    public static class CompletedDemo extends RuntimeException {
        private final Object result;
        public CompletedDemo(Object result) {
            super("Demo completed; restore fixture", null, false, false);
            this.result = result;
        }
        public Object result() { return result; }
    }
}
