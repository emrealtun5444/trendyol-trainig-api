package com.trendyol.trainingapi.presentation;

import org.hibernate.SessionEventListener;

/** Counts real JDBC executeBatch calls, rather than equating SQL statements with round trips. */
public class BatchTrace implements SessionEventListener {
    @Override
    public void jdbcExecuteBatchEnd() { SqlTrace.batchExecuted(); }
}
