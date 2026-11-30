package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.List;

/** Repository declarations are read from the same Java files used by the running services. */
@Component @Profile("demo") @RequiredArgsConstructor
public class DemoRepositoryCodes {
    private final DemoSources sources;
    private final DemoHighlights highlights;
    public record Code(String repository, String calledMethod, boolean inherited, String explanation, String kind, DemoSources.Snippet source) {}
    public record Layer(String explanation, List<Code> bad, List<Code> good) {}
    private record Ref(String repository, String method) {}
    private Ref order(String method) { return new Ref("DemoOrderRepository", method); }
    private Ref ref(String repository, String method) { return new Ref(repository, method); }
    private Layer layer(String note, List<Ref> bad, List<Ref> good, boolean contextual) {
        return new Layer(note, bad.stream().map(r -> code(r, contextual || good.contains(r) ? "shared" : "bad")).toList(),
                good.stream().map(r -> code(r, contextual || bad.contains(r) ? "shared" : "good")).toList());
    }
    private Code code(Ref ref, String kind) {
        String file = ref.repository() + ".java";
        var declaration = sources.repositoryMethod(file, ref.method());
        boolean inherited = declaration.isEmpty();
        var source = declaration.orElseGet(() -> sources.repositoryContract(file, ref.repository()));
        String description = inherited
                ? ref.method() + " Spring Data'nın " + (ref.method().equals("findAll") ? "JpaSpecificationExecutor" : "JpaRepository") + " arayüzünden miras alınır; bu repository'de ayrı SQL yazılmaz."
                : switch (ref.method()) {
                    case "findAllByOrderById" -> "Türetilmiş sorgu sipariş satırlarını ID sırasıyla getirir. İlişkiler entity mapping'indeki fetch stratejisiyle yüklenir.";
                    case "findAllWithItems" -> "JOIN FETCH sipariş ve kalemlerini birlikte getirir; servis DTO mapping'inde ek kalem SELECT'leri oluşmaz.";
                    case "findDetailWithItems" -> "Sipariş ID'sini parametre olarak bağlar; kalemler aynı sorguda yüklenir.";
                    case "findByStatusInOrderById" -> "EntityGraph items ilişkisini fetch planına ekler; JPQL elle yazılmadan ilişkiler birlikte yüklenir.";
                    case "findSummaryByStatus" -> "Page sonucu, status filtresi ve sayfalama yanında toplam sayı için COUNT sorgusu gerektirebilir.";
                    case "findSliceByStatus" -> "Slice sonraki sayfa kontrolü için fazladan bir satır okur; toplam sayı COUNT'u gerekmez.";
                    case "findProjectedByStatusOrderById" -> "Interface projection yalnızca ihtiyaç duyulan alanları seçer.";
                    case "summaries" -> "Constructor projection OrderSummary record'unu id/status alanlarıyla oluşturur.";
                    case "pageIds" -> "Önce parent sipariş ID'leri sayfalanır.";
                    case "fetchItemsByIds" -> "Sayfadaki ID'ler için kalemler ikinci sorguda JOIN FETCH ile yüklenir.";
                    case "findNativeHeadersByStatus" -> "Native sorguda status değeri bind parametresidir; girdi SQL metnine eklenmez.";
                    case "storedName" -> "Scalar sorgu veritabanındaki ad değerini okur; persistence context'teki Java nesnesiyle karşılaştırılabilir.";
                    default -> "Servis bu repository metodunu çağırır; transaction sınırı servis annotation'ıyla yönetilir.";
                };
        String anchor = inherited ? (ref.method().equals("findAll") ? "JpaSpecificationExecutor" : "JpaRepository") : switch (ref.method()) {
            case "findAllWithItems", "findDetailWithItems", "fetchItemsByIds" -> "join fetch o.items";
            case "findByStatusInOrderById" -> "@EntityGraph";
            case "summaries" -> "select new";
            case "pageIds" -> "select o.id";
            case "findNativeHeadersByStatus" -> "status = :status";
            case "storedName" -> "select c.name";
            default -> ref.method() + "(";
        };
        return new Code(ref.repository(), ref.method(), inherited, description, kind, highlights.repository(source, description, anchor));
    }
    public Layer describe(DemoCase demo) {
        return switch (demo) {
            case SELECT, JOIN_FETCH -> layer("Servislerin DTO mapping'i aynı. Fetch plansız repository metodu N+1 üretir; JOIN FETCH kullanan metot aynı veriyi tek sorguda getirir.",
                    List.of(order("findAllByOrderById")), List.of(order("findAllWithItems")), false);
            case GRAPH -> layer("Aynı servis/DTO akışında repository EntityGraph ilişkilerin birlikte yüklenmesini sağlar.",
                    List.of(order("findAllByOrderById")), List.of(order("findByStatusInOrderById")), false);
            case LAZY -> layer("Repository iki tarafta aynı. Fark, DTO mapping'i yapılırken servis transaction'ının açık olup olmamasıdır.",
                    List.of(order("findById")), List.of(order("findById")), true);
            case OSIV -> layer("OSIV kapalıyken transaction'sız servis lazy kalemlere erişemez. Doğru servis transaction içinde kalemleri fetch edip DTO döndürür.",
                    List.of(order("findById")), List.of(order("findDetailWithItems")), false);
            case BATCH -> layer("Repository sorguları JOIN FETCH kullanmaz. Batch farkını BatchOrder entity'sindeki @BatchSize(3) oluşturur.",
                    List.of(order("findAllByOrderById")), List.of(ref("BatchOrderRepository", "findAllByOrderById")), true);
            case SUBSELECT -> layer("Repository sorguları aynı parent listesini okur. SUBSELECT farkı entity annotation'ından gelir.",
                    List.of(order("findAllByOrderById")), List.of(ref("SubselectOrderRepository", "findAllByOrderById")), true);
            case JOIN_MAPPING -> layer("İki repository de ID lookup yapar. Müşteri JOIN'i JoinOrder entity mapping'inden gelir.",
                    List.of(order("findById")), List.of(ref("JoinOrderRepository", "findById")), true);
            case EAGER -> layer("Hatalı tarafta EagerOrder entity'leri tüm kalemleriyle yüklenir; başlık ekranının doğru sorgusu record projection kullanır.",
                    List.of(ref("EagerOrderRepository", "findAllByOrderById")), List.of(order("summaries")), false);
            case INTERFACE -> layer("Tam entity yüklemek yerine interface projection seçilir.", List.of(order("findAllByOrderById")), List.of(order("findProjectedByStatusOrderById")), false);
            case RECORD -> layer("İki alan için entity hydration yerine DTO constructor projection kullanılır.", List.of(order("findAllByOrderById")), List.of(order("summaries")), false);
            case PAGE -> layer("Bellekte subList yapmak yerine repository'de Page ile sayfalanır.", List.of(order("findAllByOrderById")), List.of(order("findSummaryByStatus")), false);
            case SLICE -> layer("Bu ekran yalnızca hasNext kullanır; Page yerine Slice seçilerek COUNT maliyeti kaldırılır.", List.of(order("findSummaryByStatus")), List.of(order("findSliceByStatus")), false);
            case COLLECTION_PAGE -> layer("Hatalı örnek doğrudan native JOIN satırlarına LIMIT uygular. Doğru repository önce parent ID'lerini sayfalar, sonra kalemleri fetch eder.",
                    List.of(), List.of(order("pageIds"), order("fetchItemsByIds")), false);
            case SPEC -> layer("Repository aynı Specification executor metodunu kullanır; WHERE koşullarının doğru birleşmesi servis kodundadır.", List.of(order("findAll")), List.of(order("findAll")), true);
            case NATIVE -> layer("Hatalı örnek EntityManager ile SQL metnine girdi ekler. Doğru repository native sorguyu parametre bağlayarak çalıştırır.", List.of(), List.of(order("findNativeHeadersByStatus")), false);
            case L1 -> layer("Repository aynı: findById Spring Data'dan gelir. Tek servis transaction'ında iki çağrı aynı persistence context'i paylaşır.",
                    List.of(ref("DemoCustomerRepository", "findById")), List.of(ref("DemoCustomerRepository", "findById")), true);
            case L2 -> layer("İki ürün servisi de aynı repository'yi kullanır; cache invalidation farkı ProductReadService'tedir.",
                    List.of(ref("DemoProductRepository", "findById")), List.of(ref("DemoProductRepository", "findById")), true);
            case READONLY -> layer("Repository sorguları aynı; yazım/dirty checking davranışını servis transaction'ının readOnly ayarı değiştirir.",
                    List.of(ref("DemoCustomerRepository", "findById"), ref("DemoCustomerRepository", "storedName")),
                    List.of(ref("DemoCustomerRepository", "findById"), ref("DemoCustomerRepository", "storedName")), true);
            case REQUIRED, REQUIRES_NEW -> layer("Audit servisleri aynı saveAndFlush metodunu kullanır. Atomiklik veya bağımsız commit, @Transactional propagation seçimine bağlıdır.",
                    List.of(ref("DemoAuditRepository", "saveAndFlush")), List.of(ref("DemoAuditRepository", "saveAndFlush")), true);
            case CHECKED, ROLLBACK_FOR -> layer("Her iki repository yazımı geçerlidir. Checked exception'da commit/rollback farkını servis rollbackFor kuralı oluşturur.",
                    List.of(ref("DemoAuditRepository", "saveAndFlush")), List.of(ref("DemoAuditRepository", "saveAndFlush")), true);
            case NESTED_JPA -> layer("JPA tarafı audit repository'sini kullanmayı amaçlar; varsayılan manager NESTED'i reddeder. Doğru JDBC savepoint örneğinde Spring Data repository kullanılmaz.",
                    List.of(ref("DemoAuditRepository", "save")), List.of(), true);
            case NESTED_JDBC -> layer("Hatalı taraf bağımsız audit repository transaction'ı kullanır. Doğru taraf JDBC savepoint üzerinden SQL çalıştırır.",
                    List.of(ref("DemoAuditRepository", "saveAndFlush")), List.of(), true);
            case TIMEOUT -> layer("Hatalı varsayım Java thread'inin kesilmesidir; repository çağrısı yoktur. Doğru örnekte sonraki count() erişimi transaction deadline'ını denetler.",
                    List.of(), List.of(ref("DemoCustomerRepository", "count")), true);
            case SUPPORTS, MANDATORY, NEVER, NOT_SUPPORTED -> layer("Bu teknik propagation örneği transaction varlığını veya doğrudan JPA/JDBC davranışını gösterir; gösterilen kodda Spring Data repository çağrısı yoktur.", List.of(), List.of(), true);
            default -> layer("Bu teknik örnek doğrudan EntityManager/JPA işlemini gösterir; Spring Data repository çağırmaz. Kullanılan persistence kodu servis örneğinde görünür.", List.of(), List.of(), true);
        };
    }
}
