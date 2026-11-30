package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.*;

/** Schema and sample rows come from the running H2 database, not an illustrative parallel model. */
@Component @Profile("demo") @RequiredArgsConstructor
public class DemoTableDesigns {
    private final DataSource dataSource;
    public record Column(String name, String type, boolean nullable, boolean primaryKey, boolean foreignKey, boolean focus) {}
    public record Relation(String table, String column, String targetTable, String targetColumn) {}
    public record Table(String name, String entity, List<Column> columns, List<List<String>> rows) {}
    public record Design(String strategy, String explanation, String consequence, List<Table> tables, List<Relation> relations) {}
    private record Ref(String table, String entity) {}

    public Design describe(DemoCase demo) {
        List<Ref> refs = switch (demo) {
            case MAPPED, SINGLE -> List.of(new Ref("demo_single_payment", "SinglePayment / SingleCardPayment"));
            case JOINED -> List.of(new Ref("demo_joined_payment", "JoinedPayment"), new Ref("demo_joined_card", "JoinedCardPayment"));
            case TABLE -> List.of(new Ref("demo_table_payment", "TablePayment"), new Ref("demo_table_card", "TableCardPayment"));
            default -> List.of();
        };
        if (refs.isEmpty()) return null;
        var tables = new ArrayList<Table>();
        var relations = new ArrayList<Relation>();
        try (var connection = dataSource.getConnection()) {
            var metadata = connection.getMetaData();
            for (var ref : refs) {
                String name = ref.table().toUpperCase(Locale.ROOT);
                var primaryKeys = new HashSet<String>();
                try (var keys = metadata.getPrimaryKeys(null, "PUBLIC", name)) {
                    while (keys.next()) primaryKeys.add(keys.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                }
                var foreignKeys = new HashSet<String>();
                try (var keys = metadata.getImportedKeys(null, "PUBLIC", name)) {
                    while (keys.next()) {
                        String column = keys.getString("FKCOLUMN_NAME").toLowerCase(Locale.ROOT);
                        foreignKeys.add(column);
                        relations.add(new Relation(ref.table(), column, keys.getString("PKTABLE_NAME").toLowerCase(Locale.ROOT),
                                keys.getString("PKCOLUMN_NAME").toLowerCase(Locale.ROOT)));
                    }
                }
                var columns = new ArrayList<Column>();
                try (var fields = metadata.getColumns(null, "PUBLIC", name, null)) {
                    while (fields.next()) {
                        String column = fields.getString("COLUMN_NAME").toLowerCase(Locale.ROOT);
                        boolean focus = switch (demo) {
                            case MAPPED -> column.equals("created_at");
                            case SINGLE -> column.equals("payment_type") || column.equals("card_last_four");
                            case JOINED -> column.equals("id") || column.equals("amount") || column.equals("card_last_four");
                            default -> column.equals("created_at") || column.equals("amount");
                        };
                        columns.add(new Column(column, fields.getString("TYPE_NAME"), fields.getInt("NULLABLE") != java.sql.DatabaseMetaData.columnNoNulls,
                                primaryKeys.contains(column), foreignKeys.contains(column), focus));
                    }
                }
                if (columns.isEmpty()) throw new IllegalStateException("Demo table missing: " + ref.table());
                var rows = new ArrayList<List<String>>();
                // Table identifiers are selected only from the internal switch above.
                try (var statement = connection.createStatement(); var data = statement.executeQuery("select * from " + ref.table() + " order by id fetch first 3 rows only")) {
                    while (data.next()) {
                        var row = new ArrayList<String>();
                        for (var column : columns) row.add(Objects.toString(data.getString(column.name()), "NULL"));
                        rows.add(List.copyOf(row));
                    }
                }
                tables.add(new Table(ref.table(), ref.entity(), List.copyOf(columns), List.copyOf(rows)));
            }
        } catch (SQLException e) { throw new IllegalStateException("Cannot read demo schema", e); }
        String strategy = switch (demo) { case MAPPED -> "@MappedSuperclass"; case SINGLE -> "SINGLE_TABLE"; case JOINED -> "JOINED"; default -> "TABLE_PER_CLASS"; };
        String explanation = switch (demo) {
            case MAPPED -> "Audited için ayrı tablo yok. created_at alanı concrete entity'nin demo_single_payment tablosunda bulunur. MappedSuperclass bir inheritance query stratejisi değildir.";
            case SINGLE -> "Parent ve card subclass aynı tabloda. payment_type = CARD satırın tipini belirtir; card_last_four aynı satırdadır. Ayrı card tablosu yoktur.";
            case JOINED -> "Ortak amount/created_at parent tabloda; card_last_four subclass tabloda. Subclass id hem PK hem parent id'ye FK'dir.";
            default -> "Her concrete tablo id/amount/created_at alanlarını kendi içinde taşır. Subclass parent tabloya FK ile bağlanmaz; inherited kolonlar tekrarlanır.";
        };
        String consequence = switch (demo) {
            case MAPPED -> "Concrete entity sorgulanır; Audited entity gibi sorgulanamaz.";
            case SINGLE -> "Polimorfik okuma tek tabloyu tarar; yalnızca subclass'a ait kolonlar diğer tipler için NULL kalabilir.";
            case JOINED -> "Base ve subclass alanlarını birlikte okumak JOIN gerektirir. Örnek satırlardaki aynı id bağlantıyı gösterir.";
            default -> "Polimorfik okuma UNION ALL gerektirir. Bu fixture'da base tablo boşken card tablosunda kayıt vardır; yalnızca base tabloyu okumak kaydı kaçırır.";
        };
        return new Design(strategy, explanation, consequence, List.copyOf(tables), List.copyOf(relations));
    }
}
