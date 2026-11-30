package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.List;

/** Supporting types and annotated services are excerpts of the code that actually runs. */
@Component @Profile("demo") @RequiredArgsConstructor
public class DemoCodeDetails {
    private final DemoSources sources;
    private final DemoHighlights highlights;
    public record Code(String title, String explanation, String kind, DemoSources.Snippet source) {}
    public record Layer(String explanation, List<Code> bad, List<Code> good) {}
    public record Details(String definitionTitle, List<Code> definitions, Layer transactions) {}
    private record Ref(String file, String method, String explanation) {}
    private Ref step(String method, String note) { return new Ref("TransactionSteps.java", method, note); }
    private Code definition(String file, String type, String note, String anchor) {
        return new Code(type, note, "shared", highlights.repository(sources.type(file, type), note, anchor));
    }
    private Code annotated(Ref ref, String kind) {
        return new Code(ref.file().replace(".java", "") + "." + ref.method() + "()", ref.explanation(), kind,
                highlights.repository(sources.method(ref.file(), ref.method()), ref.explanation(), "@Transactional"));
    }
    private boolean contains(List<Ref> refs, Ref ref) {
        return refs.stream().anyMatch(r -> r.file().equals(ref.file()) && r.method().equals(ref.method()));
    }
    private Layer layer(String note, List<Ref> bad, List<Ref> good) {
        return new Layer(note, bad.stream().map(r -> annotated(r, contains(good, r) ? "shared" : "bad")).toList(),
                good.stream().map(r -> annotated(r, contains(bad, r) ? "shared" : "good")).toList());
    }
    public Details describe(DemoCase demo) {
        var definitions = switch (demo) {
            case INTERFACE, NATIVE -> List.of(
                    definition("OrderView.java", "OrderView", "Closed interface projection: getter adları id/status alanlarıyla eşleşir. Spring Data sorgu sonucunu bu arayüzün proxy'siyle döndürür.", "get"),
                    definition("OrderSummary.java", "OrderSummary", "Servisin response DTO'su. Interface proxy'si API'ye dönmeden önce bu record'a çevrilir.", "Long id"));
            case RECORD, EAGER, PAGE, SLICE, SPEC -> List.of(definition("OrderSummary.java", "OrderSummary",
                    "Immutable response DTO: id ve status. Tam entity'den aynı DTO'ya map etmek de mümkündür; yalnızca bu alanların SQL'de seçilmesini repository projection'ı sağlar.", "Long id"));
            case CHECKED, ROLLBACK_FOR -> List.of(definition("TransactionSteps.java", "DemoCheckedException",
                    "Exception'dan türeyen checked exception. İki servis de aynı tipi fırlatır; commit/rollback farkı aşağıdaki rollbackFor annotation'ıdır.", "extends Exception"));
            default -> List.<Code>of();
        };
        String title = demo == DemoCase.CHECKED || demo == DemoCase.ROLLBACK_FOR ? "Checked exception tipi" : "Projection ve response tipleri";
        var required = step("required", "REQUIRED mevcut transaction'a katılır; outer rollback bu audit yazımını da geri alır.");
        var independent = step("requiresNew", "REQUIRES_NEW outer transaction'ı askıya alır; audit yazımı bağımsız commit olur.");
        var nested = new Ref("JdbcTransactionSteps.java", "nested", "Aynı JDBC connection'da savepoint: bu RuntimeException yalnızca inner yazımı rollback eder.");
        var outer = new Ref("JdbcNestedService.java", "completeOuterAfterInnerFailure", "REQUIRED JDBC transaction'ı açar. Ayrı bean'deki NESTED çağrısının hatası yakalanır; outer yazım commit olur.");
        var transactions = switch (demo) {
            case REQUIRED -> layer("Atomik yazım için REQUIRED. Annotation'lar ayrı Spring bean'inde çalışır; alttaki çağrı senaryosu outer rollback'i tetikler.", List.of(required, independent), List.of(required));
            case REQUIRES_NEW -> layer("Audit outer işlem başarısız olsa da saklanacaksa REQUIRES_NEW seçilir. Aynı annotation farklı iş gereksinimlerinde farklı sonuç verebilir.", List.of(required), List.of(required, independent));
            case SUPPORTS -> layer("SUPPORTS varsa transaction'a katılır, yoksa yeni transaction açmaz. Hatalı çağrı senaryosundaki persist bu yüzden TransactionRequiredException üretir.",
                    List.of(step("supports", "SUPPORTS transaction açmaz; transaction dışındaki JPA yazımı geçersizdir.")),
                    List.of(step("supports", "Aynı annotation opsiyonel transaction bağlamını okumak için kullanılır.")));
            case NOT_SUPPORTED -> layer("NOT_SUPPORTED mevcut transaction'ı askıya alır. Annotation'lı JDBC yazım autocommit olur; outer rollback onu geri alamaz.",
                    List.of(step("writeWithoutTransaction", "Atomik olması gereken yazımı NOT_SUPPORTED altında yapmak outer rollback sonrasında kayıt bırakır.")),
                    List.of(step("notSupported", "Transaction dışında çalışması gereken işlemde askıya alma bilinçli olarak kullanılır.")));
            case MANDATORY -> layer("MANDATORY iki tarafta aynı. Transaction'sız çağrı IllegalTransactionStateException üretir; mevcut transaction içindeki çağrı ona katılır.",
                    List.of(step("mandatory", "Mevcut transaction zorunludur. Hata, transaction'sız çağrıdan gelir.")), List.of(step("mandatory", "Çağıran transaction açar; bu servis mevcut transaction'a katılır.")));
            case NEVER -> layer("NEVER iki tarafta aynı. Aktif transaction'dan çağrı IllegalTransactionStateException üretir; transaction dışındaki çağrı geçerlidir.",
                    List.of(step("never", "Aktif transaction varken bu servis çağrılamaz.")), List.of(step("never", "Bu servis transaction dışından çağrılır.")));
            case NESTED_JPA -> layer("JPA manager ile NESTED, NestedTransactionNotSupportedException üretir. Çalışan tarafta JDBC manager adı annotation'da açıkça seçilir; savepoint JPA entity state'ini geri almaz.",
                    List.of(step("nestedJpa", "Varsayılan JpaTransactionManager savepoint/NESTED'i desteklemez; servis gövdesinden önce hata oluşur.")), List.of(outer, nested));
            case NESTED_JDBC -> layer("REQUIRES_NEW bağımsız commit'tir; NESTED mevcut JDBC transaction'ında savepoint'tir. Sağ tarafta manager ve propagation annotation'da görünür.", List.of(independent), List.of(outer, nested));
            case CHECKED, ROLLBACK_FOR -> layer("İki servis de aynı audit'i yazar ve aynı checked exception'ı fırlatır. Varsayılan @Transactional commit eder (1 kayıt); rollbackFor bu exception için rollback yapar (0 kayıt). Exception'ı çağıranın yakalaması bu kuralı değiştirmez.",
                    List.of(step("defaultChecked", "Checked exception varsayılan rollback kuralına girmez: exception fırlatılsa da audit commit olur.")),
                    List.of(step("rollbackChecked", "rollbackFor = DemoCheckedException.class checked exception'ı rollback kuralına ekler; audit geri alınır.")));
            case TIMEOUT -> layer("timeout annotation'ı Java thread'ini kesmez. Sağdaki servis deadline sonrasındaki DB erişiminde timeout hatasını gözlemler.",
                    List.of(step("timeoutDoesNotInterruptJava", "DB erişimi yokken uyuyan Java kodu tamamlanır.")), List.of(step("timeout", "İkinci count() transaction deadline'ını denetler.")));
            default -> new Layer("", List.of(), List.of());
        };
        return new Details(title, definitions, transactions);
    }
}
