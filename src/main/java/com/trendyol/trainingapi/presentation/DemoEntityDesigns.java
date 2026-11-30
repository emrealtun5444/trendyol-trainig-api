package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.util.List;

/** Actual entity source used by each side of a lesson, including annotation declarations. */
@Service @Profile("demo") @RequiredArgsConstructor
public class DemoEntityDesigns {
    private final DemoSources sources;
    public record Design(String title, String effect, DemoSources.Snippet source) {}
    public record Description(String explanation, boolean sameMapping, List<Design> bad, List<Design> good) {}
    private Design model(String type, String effect) { return design(type + ".java", type, effect); }
    private Design design(String file, String type, String effect) { return new Design(type, effect, sources.type(file, type)); }
    private Description pair(String explanation, List<Design> bad, List<Design> good) {
        boolean same = bad.stream().map(d -> d.source().file() + ":" + d.title()).toList()
                .equals(good.stream().map(d -> d.source().file() + ":" + d.title()).toList());
        return new Description(explanation, same, bad, good);
    }
    private Description same(String explanation, Design... designs) { return pair(explanation, List.of(designs), List.of(designs)); }
    private Design order() { return model("DemoOrder", "items LAZY + SELECT; customer/address LAZY; cascade ve ilişki sahibi annotation'ları burada."); }
    private Design item() { return model("DemoItem", "order_id foreign key'inin sahibi DemoItem.order; parent koleksiyonu mappedBy ile inverse taraftır."); }
    public Description describe(DemoCase demo) {
        return switch (demo) {
            case EAGER -> pair("EAGER kalemleri ihtiyaç olmasa da yükler. Doğru tarafta aynı tablonun normal mapping'i ve projection sorgusu kullanılır.",
                    List.of(design("FetchViews.java", "EagerOrder", "@OneToMany(fetch = EAGER) ve SELECT: erken yükleme tek JOIN garantisi değildir.")), List.of(order()));
            case BATCH -> pair("Aynı demo_order tablosundaki altı sipariş okunur; alternatif read-only mapping koleksiyonları üçlü gruplar.",
                    List.of(order(), item()), List.of(design("FetchViews.java", "BatchOrder", "@BatchSize(size = 3) koleksiyon SELECT'lerini gruplar."), item()));
            case SUBSELECT -> pair("Aynı satırların koleksiyon fetch planı değişir: parent başına SELECT yerine tüm parent sonuç kümesine SUBSELECT.",
                    List.of(order(), item()), List.of(design("FetchViews.java", "SubselectOrder", "@Fetch(FetchMode.SUBSELECT) tüm sonuç kümesinin koleksiyonlarını yükler."), item()));
            case JOIN_MAPPING -> pair("Entity lookup'ta müşteri için ayrı SELECT yerine JOIN kullanılır. LAZY/EAGER ve @Fetch(JOIN) annotation'larını karşılaştır.",
                    List.of(order()), List.of(design("FetchViews.java", "JoinOrder", "@ManyToOne(EAGER) + @Fetch(JOIN) doğrudan lookup'ta müşteri JOIN'i oluşturur.")));
            case CASCADE_PERSIST, CASCADE_MERGE, CASCADE_REMOVE, ORPHAN -> pair("Hatalı örneğin parent mapping'inde cascade ve orphanRemoval yok. Doğru örnekte sahip olunan child'lara ALL ve orphanRemoval uygulanır.",
                    List.of(model("NoCascadeParent", "@OneToMany var; cascade ve orphanRemoval tanımlı değil."), model("NoCascadeChild", "Parent operasyonu bu child'a otomatik yayılmaz.")),
                    List.of(order(), item(), model("DemoAddress", "Sahip olunan adres: DemoOrder üzerinde CascadeType.ALL + orphanRemoval.")));
            case CASCADE_ALL -> same("Entity ortak tag'lere REMOVE yaymaz. Hatalı senaryo ortak tag'i açıkça silmeye çalışır; doğru senaryo ALL'ı sahip olunan item/adres için kullanır.",
                    order(), model("DemoTag", "Paylaşılan ManyToMany kaydıdır; sipariş silindiğinde yaşamalıdır."), model("DemoAddress", "Parent'a ait OneToOne adres yaşam döngüsü parent tarafından yönetilir."));
            case RELATIONSHIPS -> same("Mapping aynı: yanlış kullanım yalnızca inverse listeyi değiştirir. Doğru addItem() yardımcı metodu FK sahibi tarafı da kurar.",
                    order(), item(), model("DemoAddress", "OneToOne: address_id sipariş tablosunda."), model("DemoTag", "ManyToMany: bağlantılar demo_order_tag join tablosunda."));
            case MAPPED -> pair("Audited @MappedSuperclass'tır, entity olarak sorgulanamaz. Alanları concrete entity tablosuna taşınır.",
                    List.of(design("InheritanceModels.java", "Audited", "Ortak createdAt alanı ve @PrePersist callback'i; ayrı entity/tablo yok.")),
                    List.of(design("InheritanceModels.java", "SinglePayment", "Concrete @Entity Audited alanlarını miras alır."), design("InheritanceModels.java", "Audited", "Audit alanının kaynak mapping'i.")));
            case SINGLE -> same("Entity tasarımı SINGLE_TABLE: ayrı subclass tablosu beklemek yanlış. payment_type discriminator'ını göster.",
                    design("InheritanceModels.java", "SinglePayment", "@Inheritance(SINGLE_TABLE) + @DiscriminatorColumn(payment_type)."),
                    design("InheritanceModels.java", "SingleCardPayment", "@DiscriminatorValue(CARD); parent ile aynı tabloda."));
            case JOINED -> same("Base amount alanı parent tabloda, cardLastFour subclass tablosunda. Entity sorgusu iki tabloyu birleştirir.",
                    design("InheritanceModels.java", "JoinedPayment", "@Inheritance(JOINED), demo_joined_payment tablosu."),
                    design("InheritanceModels.java", "JoinedCardPayment", "demo_joined_card tablosu; aynı primary key ile parent'a bağlanır."));
            case TABLE -> same("TABLE_PER_CLASS'ta subclass kendi tablosunda inherited alanları da taşır. Polimorfik entity sorgusu UNION ALL üretir.",
                    design("InheritanceModels.java", "TablePayment", "@Inheritance(TABLE_PER_CLASS); base tablo subclass satırlarını içermez."),
                    design("InheritanceModels.java", "TableCardPayment", "demo_table_card kendi id/amount/audit/card alanlarını taşır."));
            case IDENTITY -> pair("Batch insert davranışını kimlik üretim stratejisi değiştirir. İki tarafta da 20 satır insert edilir.",
                    List.of(model("DemoIdentityRow", "@GeneratedValue(IDENTITY): kimlik için INSERT hemen çalışır.")),
                    List.of(model("DemoCustomer", "@GeneratedValue(SEQUENCE): INSERT'ler JDBC batch içinde gruplanabilir.")));
            case L2 -> same("Entity L2 cache için @Cacheable ve READ_WRITE olarak işaretli. İki kullanımda mapping aynı; hatalı taraf her okuma öncesi cache'i evict eder.",
                    model("DemoProduct", "Hibernate @Cache(READ_WRITE); demo profilinde JCache/Caffeine provider etkin."));
            case LIFECYCLE, L1, SEQUENCE, READONLY, TIMEOUT -> same("Entity mapping aynı kalır. Farkı managed/detached state, persistence context, flush düzeni veya transaction ayarı oluşturur.",
                    model("DemoCustomer", "SEQUENCE id, name/email alanları; state ve transaction davranışı service metotlarında gösterilir."));
            case REQUIRED, REQUIRES_NEW, CHECKED, ROLLBACK_FOR -> same("İki taraf da aynı audit entity'sini yazar. Commit/rollback sonucu entity mapping'inden değil @Transactional kurallarından gelir.",
                    model("DemoAudit", "SEQUENCE id ve label; işlem tamamlandıktan sonra audit satırları sayılır ve temizlenir."));
            case NESTED_JPA, NESTED_JDBC -> pair("Hatalı tarafta JPA audit yazımı / bağımsız transaction; doğru tarafta JDBC ve DataSourceTransactionManager savepoint kullanılır.",
                    List.of(model("DemoAudit", "JPA transaction / REQUIRES_NEW örneğinin audit tablosu.")),
                    List.of(model("DemoIdentityRow", "JDBC servisleri bu tabloya yazar; @Transactional(transactionManager = demoJdbcTransactionManager, propagation = NESTED) JDBC savepoint'i yönetir.")));
            case SUPPORTS -> pair("Hatalı kullanım transaction olmadan audit persist etmeyi dener. Doğru örnek transaction varlığını denetler; entity yazmaz.",
                    List.of(model("DemoAudit", "Bu entity'yi persist etmek aktif JPA transaction gerektirir.")), List.of());
            case NOT_SUPPORTED -> pair("Hatalı kullanım transaction askıdayken JDBC ile autocommit yazar. Doğru örnek yalnızca askıya alma/geri dönme durumunu gösterir.",
                    List.of(model("DemoIdentityRow", "Transaction dışındaki JDBC insert outer rollback'e katılmaz.")), List.of());
            case MANDATORY, NEVER -> same("Bu senaryo entity okumaz veya yazmaz; transaction varlığını denetler. Etkili tasarım @Transactional propagation annotation'ıdır; sonraki adımda gösterilir.");
            case SPEC -> same("Entity mapping aynı. customer JOIN'i ManyToOne ilişkisi üzerinden kurulur; sonuç farkını specification'ların AND ile birleşmesi oluşturur.",
                    order(), model("DemoCustomer", "Specification customer.email alanını bu ilişki üzerinden filtreler."));
            case INDEX -> same("@Table üzerindeki (customer_id, status) composite index aynı. Farkı sorgunun indeksli kolona CAST uygulaması oluşturur.", order());
            case GRAPH -> same("Entity mapping aynı kalır; repository @EntityGraph(attributePaths = items) fetch planını değiştirir.", order(), item());
            case LAZY, OSIV -> same("Sipariş detay API'sinde open-in-view=false. Entity mapping aynı: servis @Transactional değilse repository dönüşünde transaction kapanır. Doğru servis DTO mapping'i transaction içinde yapar; manuel initialize/clear kullanılmaz.", order(), item());
            case SELECT, JOIN_FETCH, INTERFACE, RECORD, PAGE, SLICE, COLLECTION_PAGE, NATIVE -> same("Sipariş listeleme servisi @Transactional(readOnly = true) ile repository'den okuyup DTO döndürür. Farkı projection veya repository fetch/pagination planı oluşturur; transaction tek başına N+1'i çözmez.", order(), item());
        };
    }
}
