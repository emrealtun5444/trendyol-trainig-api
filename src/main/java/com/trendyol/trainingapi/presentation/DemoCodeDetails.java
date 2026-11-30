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
    private Ref flow(String method, String note) { return new Ref("TransactionFlowService.java", method, note); }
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
        var atomicFlow = flow("requiredAndFail", "Outer servis REQUIRED ile transaction açar. RuntimeException outer ve REQUIRED child yazımını birlikte rollback eder.");
        var independentFlow = flow("independentAuditAndFail", "Outer servis REQUIRED ile transaction açar; REQUIRES_NEW child bağımsız commit eder. Outer RuntimeException bu child commit'ini geri alamaz.");
        var nested = new Ref("JdbcTransactionSteps.java", "nested", "Aynı JDBC connection'da savepoint: bu RuntimeException yalnızca inner yazımı rollback eder.");
        var outer = new Ref("JdbcNestedService.java", "completeOuterAfterInnerFailure", "REQUIRED JDBC transaction'ı açar. Ayrı bean'deki NESTED çağrısının hatası yakalanır; outer yazım commit olur.");
        var transactions = switch (demo) {
            case L2 -> layer("İki ürün okuması ayrı servis çağrılarıdır; her biri kendi @Transactional(readOnly = true) sınırında DTO döndürür. L2 cache farkı transaction sınırından değil, her çağrıda cache invalidation yapılmasından gelir.",
                    List.of(new Ref("ProductReadService.java", "productDetailsWithForcedRefresh", "Her transaction'da entity cache'i silmek iki SELECT'e yol açar.")),
                    List.of(new Ref("ProductReadService.java", "productDetails", "Servis çağrıları arasında Hibernate entity cache'i korunur; ikinci okuma cache'den gelir.")));
            case REQUIRED -> layer("Outer ve child servislerde transaction sınırları annotation'dır. Atomik yazım için child REQUIRED ile outer transaction'a katılır; RuntimeException tümünü rollback eder.", List.of(independentFlow, required, independent), List.of(atomicFlow, required));
            case REQUIRES_NEW -> layer("Outer servis de annotation ile transaction açar. Audit outer işlem başarısız olsa da saklanacaksa child REQUIRES_NEW seçilir.", List.of(atomicFlow, required), List.of(independentFlow, required, independent));
            case SUPPORTS -> layer("SUPPORTS varsa transaction'a katılır, yoksa yeni transaction açmaz. Hatalı çağrı senaryosundaki persist bu yüzden TransactionRequiredException üretir.",
                    List.of(step("supports", "SUPPORTS transaction açmaz; transaction dışındaki JPA yazımı geçersizdir.")),
                    List.of(flow("supportsWithinTransaction", "Annotation'lı outer servis transaction açar; SUPPORTS child mevcut transaction'a katılır."), step("supports", "Aynı annotation opsiyonel transaction bağlamını okumak için kullanılır.")));
            case NOT_SUPPORTED -> layer("NOT_SUPPORTED mevcut transaction'ı askıya alır. Annotation'lı JDBC yazım autocommit olur; outer rollback onu geri alamaz.",
                    List.of(flow("nonTransactionalWriteAndFail", "Outer REQUIRED servis RuntimeException ile rollback olur; NOT_SUPPORTED child yazımı transaction dışında kalır."), step("writeWithoutTransaction", "Atomik olması gereken yazımı NOT_SUPPORTED altında yapmak outer rollback sonrasında kayıt bırakır.")),
                    List.of(flow("notSupportedWithinTransaction", "Annotation'lı outer servis child çağrısından önce ve sonra transaction'ın aktif olduğunu gösterir."), step("notSupported", "Transaction dışında çalışması gereken işlemde askıya alma bilinçli olarak kullanılır.")));
            case MANDATORY -> layer("MANDATORY iki tarafta aynı. Transaction'sız çağrı IllegalTransactionStateException üretir; mevcut transaction içindeki çağrı ona katılır.",
                    List.of(step("mandatory", "Mevcut transaction zorunludur. Hata, transaction'sız çağrıdan gelir.")), List.of(flow("mandatoryWithinTransaction", "REQUIRED annotation'ı çağıran serviste transaction açar."), step("mandatory", "Çağıran transaction açar; bu servis mevcut transaction'a katılır.")));
            case NEVER -> layer("NEVER iki tarafta aynı. Aktif transaction'dan çağrı IllegalTransactionStateException üretir; transaction dışındaki çağrı geçerlidir.",
                    List.of(flow("neverWithinTransaction", "REQUIRED outer servis aktif transaction içinden NEVER child'ı çağırır; child gövdesinden önce hata oluşur."), step("never", "Aktif transaction varken bu servis çağrılamaz.")), List.of(step("never", "Bu servis transaction dışından çağrılır.")));
            case NESTED_JPA -> layer("JPA manager ile NESTED, NestedTransactionNotSupportedException üretir. Çalışan tarafta JDBC manager adı annotation'da açıkça seçilir; savepoint JPA entity state'ini geri almaz.",
                    List.of(flow("nestedJpaWithinTransaction", "Outer JPA transaction'ı REQUIRED annotation'ıyla başlar."), step("nestedJpa", "Varsayılan JpaTransactionManager savepoint/NESTED'i desteklemez; servis gövdesinden önce hata oluşur.")), List.of(outer, nested));
            case NESTED_JDBC -> layer("REQUIRES_NEW bağımsız commit'tir; NESTED mevcut JDBC transaction'ında savepoint'tir. Outer ve child sınırları annotation'da görünür.", List.of(independentFlow, independent), List.of(outer, nested));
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
