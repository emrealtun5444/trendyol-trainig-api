package com.trendyol.trainingapi.presentation;

import org.hibernate.engine.jdbc.internal.FormatStyle;
import java.util.NoSuchElementException;

/** Presentation formatting preserves quoted values and SQL comments; it never changes executed SQL. */
public final class DemoSqlFormatting {
    private DemoSqlFormatting() {}
    public static String format(String sql) {
        char quote = 0;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i), next = i + 1 < sql.length() ? sql.charAt(i + 1) : 0;
            if (quote != 0) {
                if (c == quote) { if (next == quote) i++; else quote = 0; }
                continue;
            }
            if (c == '\'' || c == '"') { quote = c; continue; }
            // The deliberate SQL injection example ends in a comment containing an unmatched quote.
            // Hibernate's formatter treats that quote as a string; format the statement and retain the comment separately.
            if (c == '-' && next == '-' && sql.indexOf('\n', i) < 0) {
                return basic(sql.substring(0, i)) + "\n" + sql.substring(i);
            }
        }
        return basic(sql);
    }
    private static String basic(String sql) {
        try { return FormatStyle.BASIC.getFormatter().format(sql).strip(); }
        catch (NoSuchElementException unsupportedSyntax) { return sql.strip(); }
    }
}
