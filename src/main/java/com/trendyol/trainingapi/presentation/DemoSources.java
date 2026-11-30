package com.trendyol.trainingapi.presentation;

import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/** Only packaged, explicitly listed Java files can be viewed; never reads arbitrary filesystem paths. */
@Component @Profile("demo")
public class DemoSources {
    public record File(String name, String path, String group) {}
    public record Highlight(int line, String reason) {}
    public record Snippet(String file, String method, int line, String code, List<Highlight> highlights) {
        public Snippet(String file, String method, int line, String code) { this(file, method, line, code, List.of()); }
    }
    private static final List<File> FILES;
    static {
        var files = new ArrayList<File>();
        for (String name : List.of("FetchExamples", "QueryExamples", "EntityExamples", "CacheExamples", "TransactionExamples", "TransactionSteps", "PitfallExamples",
                "TransactionFlowService", "DemoRollbackSandbox", "DemoSeeder", "DemoCodeDetails", "DemoTableDesigns", "DemoSqlFormatting", "JdbcNestedService", "JdbcTransactionSteps", "DemoRepositoryCodes", "DemoOrderRepository", "BatchOrderRepository", "SubselectOrderRepository", "EagerOrderRepository", "JoinOrderRepository",
                "DemoCustomerRepository", "DemoProductRepository", "DemoAuditRepository", "CustomerReadService", "ProductReadService", "OrderCard", "OrderListResult", "DemoFixtureIds",
                "PresentationOrderController", "PresentationOrderErrors", "OrderView", "OrderSummary", "DemoCase", "DemoConfiguration", "DemoRunner", "DemoLessons", "DemoEntityDesigns", "DemoHighlights", "DemoSources", "DemoController", "DemoHomeController", "SqlTrace", "BatchTrace", "DemoSessionAdapter"))
            files.add(new File(name + ".java", name + ".java", "Örnekler ve altyapı"));
        for (String name : List.of("DemoOrder", "DemoItem", "DemoCustomer", "DemoAddress", "DemoTag", "DemoProduct", "DemoAudit", "DemoIdentityRow", "FetchViews", "InheritanceModels", "NoCascadeParent", "NoCascadeChild"))
            files.add(new File(name + ".java", "model/" + name + ".java", "Entity mapping'leri"));
        FILES = List.copyOf(files);
    }
    public List<File> files() { return FILES; }
    public String read(String name) {
        var file = FILES.stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        try { return new ClassPathResource("demo-source/" + file.path()).getContentAsString(StandardCharsets.UTF_8); }
        catch (IOException e) { throw new IllegalStateException("Packaged source missing: " + name, e); }
    }
    public Snippet method(String file, String method) {
        String source = read(file);
        var matcher = Pattern.compile("(?m)^    public [^\\n]*\\b" + Pattern.quote(method) + "\\(").matcher(source);
        if (!matcher.find()) throw new IllegalStateException("Source method missing: " + file + ":" + method);
        int start = matcher.start();
        // Include the transactional annotation immediately before the method declaration.
        int previous = source.lastIndexOf('\n', Math.max(0, start - 2)) + 1;
        if (source.substring(previous, start).stripLeading().startsWith("@")) start = previous;
        int opening = source.indexOf('{', matcher.end());
        int end = closingBrace(source, opening) + 1;
        return new Snippet(file, method, 1 + (int) source.substring(0, start).chars().filter(c -> c == '\n').count(), source.substring(start, end).stripIndent());
    }
    public Snippet type(String file, String type) {
        String source = read(file);
        var matcher = Pattern.compile("(?m)^[ \\t]*public (?:abstract |static |final )*(?:class|interface|record) " + Pattern.quote(type) + "\\b").matcher(source);
        if (!matcher.find()) throw new IllegalStateException("Source type missing: " + file + ":" + type);
        int start = matcher.start();
        while (start > 0) {
            int previous = source.lastIndexOf('\n', Math.max(0, start - 2)) + 1;
            if (!source.substring(previous, start).stripLeading().startsWith("@")) break;
            start = previous;
        }
        int end = closingBrace(source, source.indexOf('{', matcher.end())) + 1;
        return new Snippet(file, type, 1 + (int) source.substring(0, start).chars().filter(c -> c == '\n').count(), source.substring(start, end).stripIndent());
    }
    public Optional<Snippet> repositoryMethod(String file, String method) {
        String source = read(file);
        var matcher = Pattern.compile("(?m)^[ \\t]+(?:public )?[\\w<>,? \\[\\].]+\\b" + Pattern.quote(method) + "\\([^;]*?\\);\\s*$").matcher(source);
        if (!matcher.find()) return Optional.empty(); // Inherited JpaRepository / JpaSpecificationExecutor method.
        int start = matcher.start();
        while (start > 0) {
            int previous = source.lastIndexOf('\n', Math.max(0, start - 2)) + 1;
            String line = source.substring(previous, start).strip();
            if (line.isEmpty() || line.endsWith(";") || line.contains("interface ") || line.endsWith("}")) break;
            start = previous;
        }
        int end = source.indexOf(';', matcher.start()) + 1;
        return Optional.of(new Snippet(file, method, 1 + (int) source.substring(0, start).chars().filter(c -> c == '\n').count(), source.substring(start, end).stripIndent()));
    }
    public Snippet repositoryContract(String file, String type) {
        var source = type(file, type);
        // Inherited methods have no local declaration: show the actual extends clause.
        int end = source.code().indexOf('\n', source.code().indexOf('{'));
        return new Snippet(file, type, source.line(), end < 0 ? source.code() : source.code().substring(0, end));
    }
    // Braces inside strings and comments must not truncate runnable snippets.
    private int closingBrace(String source, int opening) {
        int depth = 0; char quote = 0; boolean lineComment = false, blockComment = false;
        for (int i = opening; i < source.length(); i++) {
            char c = source.charAt(i), next = i + 1 < source.length() ? source.charAt(i + 1) : 0;
            if (lineComment) { if (c == '\n') lineComment = false; continue; }
            if (blockComment) { if (c == '*' && next == '/') { blockComment = false; i++; } continue; }
            if (quote != 0) { if (c == '\\') i++; else if (c == quote) quote = 0; continue; }
            if (c == '/' && next == '/') { lineComment = true; i++; continue; }
            if (c == '/' && next == '*') { blockComment = true; i++; continue; }
            if (c == '"' || c == '\'') { quote = c; continue; }
            if (c == '{') depth++;
            if (c == '}' && --depth == 0) return i;
        }
        throw new IllegalStateException("Unbalanced source braces");
    }
}
