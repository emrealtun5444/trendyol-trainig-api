package com.trendyol.trainingapi.presentation;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import java.util.ArrayList;
import java.util.List;

/** Thread-local collection: each demo response contains only that request's SQL. */
public class SqlTrace implements StatementInspector {
    private static final ThreadLocal<Measurement> CURRENT = new ThreadLocal<>();

    public static void begin() { CURRENT.set(new Measurement()); }
    public static Measurement end() {
        var result = CURRENT.get();
        CURRENT.remove();
        return result;
    }
    public static void batchExecuted() {
        var current = CURRENT.get();
        if (current != null) current.batches++;
    }
    @Override
    public String inspect(String sql) {
        recordJdbc(sql);
        return sql;
    }
    public static void recordJdbc(String sql) {
        var current = CURRENT.get();
        if (current != null) current.sql.add(sql);
    }
    public static class Measurement {
        public final List<String> sql = new ArrayList<>();
        public int batches;
    }
}
