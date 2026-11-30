package com.trendyol.trainingapi.presentation;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Arrays;
import java.util.List;

@RestController @Profile("demo") @RequestMapping("/api/demo") @RequiredArgsConstructor
@Tag(name = "JPA Presentation", description = "PDF sırasıyla çalıştırılabilir 44 örnek")
public class DemoController {
    private final DemoRunner runner;
    private final DemoLessons lessons;
    private final DemoSources sources;
    @GetMapping("/cases")
    public List<DemoCase.Description> cases() { return Arrays.stream(DemoCase.values()).map(DemoCase::description).toList(); }
    @PostMapping("/cases/{id}")
    @Operation(summary = "Case çalıştır; sonucu, SQL'leri ve JDBC batch sayısını göster")
    public DemoRunner.Result run(@PathVariable String id) { return runner.run(DemoCase.byId(id)); }
    @GetMapping("/lessons/{id}")
    public DemoLessons.Description lesson(@PathVariable String id) { return lessons.describe(DemoCase.byId(id)); }
    @PostMapping("/cases/{id}/comparison")
    @Operation(summary = "Hatalı ve doğru kullanımı aynı fixture üzerinde çalıştır")
    public DemoRunner.Comparison compare(@PathVariable String id) { return runner.compare(DemoCase.byId(id)); }
    @GetMapping("/sources")
    public List<DemoSources.File> sourceFiles() { return sources.files(); }
    @GetMapping(value = "/sources/{name}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String source(@PathVariable String name) {
        return sources.read(name);
    }
}
