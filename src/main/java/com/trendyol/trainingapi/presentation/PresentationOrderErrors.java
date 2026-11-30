package com.trendyol.trainingapi.presentation;

import org.hibernate.LazyInitializationException;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Makes the deliberately incorrect endpoint's real error visible during the presentation. */
@Profile("demo") @Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = PresentationOrderController.class)
public class PresentationOrderErrors {
    @ExceptionHandler(LazyInitializationException.class)
    public ProblemDetail lazyReadAfterTransaction(LazyInitializationException failure) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, failure.getMessage());
        problem.setTitle("LazyInitializationException");
        problem.setProperty("openInView", false);
        problem.setProperty("reason", "DTO mapping accesses lazy items after the repository transaction has ended.");
        return problem;
    }
}
