package com.trendyol.trainingapi.presentation;

/** PDF slide numbers, executable case IDs, and the source to open during the presentation. */
public enum DemoCase {
    LAZY("fetch-lazy", "Sipariş detayı · LAZY", "3", "FetchExamples", "@Transactional sipariş servisi, lazy kalemleri DTO'ya transaction içinde dönüştürür."),
    EAGER("fetch-eager", "Sipariş başlıkları · EAGER", "3", "FetchExamples", "Başlık listesi kalemleri kullanmaz; EAGER yine de ek SELECT'lerle yükler."),
    SELECT("fetch-select", "Sipariş listesi · N+1", "4–5, 10", "FetchExamples", "Transaction açık olsa da fetch plansız DTO mapping altı ek sorgu üretir."),
    BATCH("fetch-batch", "@BatchSize(3)", "6, 10", "FetchExamples", "Aynı altı koleksiyonu üçlü gruplarla yükle."),
    SUBSELECT("fetch-subselect", "FetchMode.SUBSELECT", "7, 10", "FetchExamples", "Ana sorgu ve tüm koleksiyonlar için bir alt sorgu."),
    JOIN_MAPPING("fetch-join-mapping", "Müşteri bilgisi · @Fetch(JOIN)", "8", "FetchExamples", "Sipariş ID'siyle operasyon ekranına müşteri bilgisi getir."),
    JOIN_FETCH("fetch-join", "Sipariş listesi · JOIN FETCH", "8–10", "FetchExamples", "Repository JOIN FETCH sorgusunu servis içinde DTO'ya dönüştür; altı sipariş ve 18 kalem tek SELECT."),
    GRAPH("entity-graph", "Sipariş listesi · EntityGraph", "9–10", "FetchExamples", "Repository EntityGraph ile fetch planını tanımlar; servis @Transactional ile DTO döndürür."),
    INTERFACE("projection-interface", "Interface Projection", "11", "QueryExamples", "Sadece id ve status kolonlarını seç."),
    RECORD("projection-record", "Class / Record Projection", "11", "QueryExamples", "JPQL constructor expression ve Java record DTO."),
    PAGE("pagination-page", "Page + COUNT", "12", "QueryExamples", "Toplam kayıt sayısını hesaplayan COUNT sorgusunu gözle."),
    SLICE("pagination-slice", "Slice", "12", "QueryExamples", "COUNT yerine size+1 kayıt ile hasNext hesapla."),
    COLLECTION_PAGE("pagination-collection", "Collection Fetch + Pagination", "12", "QueryExamples", "Önce parent ID'leri sayfala, ardından ilişkileri yükle."),
    SPEC("specification", "Specifications + JOIN", "13", "QueryExamples", "Status ve müşteri email kriterlerini AND ile birleştir."),
    NATIVE("native-query", "Native SQL", "13", "QueryExamples", "Status bazında GROUP BY sorgusu."),
    CASCADE_PERSIST("cascade-persist", "Cascade PERSIST", "14", "EntityExamples", "Parent persist edildiğinde child ve adres de kaydedilir."),
    CASCADE_MERGE("cascade-merge", "Cascade MERGE", "14", "EntityExamples", "Detached graph'ı managed kopyaya birleştir."),
    CASCADE_REMOVE("cascade-remove", "Cascade REMOVE", "14", "EntityExamples", "Parent delete child'ları siler; ortak tag korunur."),
    CASCADE_ALL("cascade-all", "Cascade ALL / REFRESH / DETACH", "14", "EntityExamples", "ALL, PERSIST/MERGE/REMOVE dışında REFRESH ve DETACH içerir."),
    ORPHAN("orphan-removal", "orphanRemoval", "14", "EntityExamples", "Koleksiyondan çıkan child silinir; parent kalır."),
    RELATIONSHIPS("relationships", "JPA Relationships", "15", "EntityExamples", "OneToOne, ManyToOne, OneToMany ve ManyToMany; ilişki sahibi."),
    MAPPED("inheritance-mapped-superclass", "MappedSuperclass", "16", "EntityExamples", "Ortak audit alanı alt tablolara taşınır."),
    SINGLE("inheritance-single-table", "SINGLE_TABLE", "17", "EntityExamples", "Tek tablo ve discriminator kolonu."),
    JOINED("inheritance-joined", "JOINED", "18", "EntityExamples", "Base/subclass tabloları LEFT JOIN ile okunur."),
    TABLE("inheritance-table-per-class", "TABLE_PER_CLASS", "19", "EntityExamples", "Polimorfik sorguda UNION ALL oluşur."),
    LIFECYCLE("entity-lifecycle", "Hibernate Lifecycle / Dirty Checking", "20–24", "EntityExamples", "Transient → managed → detached → merge → removed."),
    SEQUENCE("batch-sequence", "SEQUENCE + Batch Insert", "25", "EntityExamples", "60 insert, batch_size=20; gerçek JDBC batch sayısını gözle."),
    IDENTITY("batch-identity", "IDENTITY + Insert", "25", "EntityExamples", "20 insert: IDENTITY insert batching'i engeller."),
    L1("cache-first-level", "First Level Cache", "26", "CustomerReadService", "Müşteri servisi: aynı @Transactional işlemde iki find, tek entity SELECT."),
    L2("cache-second-level", "Ürün detayı · Second Level Cache", "27", "CacheExamples", "Peş peşe iki ürün detayı servis çağrısı arasında Hibernate JCache hit."),
    INDEX("index-strategy", "Composite Index / EXPLAIN", "28", "EntityExamples", "(customer_id, status) indeksi ve leftmost prefix sorgusunu karşılaştır."),
    REQUIRED("tx-required", "Propagation REQUIRED", "30", "TransactionExamples", "Child outer transaction'a katılır; tamamı rollback olur."),
    REQUIRES_NEW("tx-requires-new", "Propagation REQUIRES_NEW", "30", "TransactionExamples", "Outer rollback olurken inner commit kalır; ek connection kullanılır."),
    SUPPORTS("tx-supports", "Propagation SUPPORTS", "30", "TransactionExamples", "Transaction varsa katılır, yoksa oluşturmaz."),
    NOT_SUPPORTED("tx-not-supported", "Propagation NOT_SUPPORTED", "30", "TransactionExamples", "Mevcut transaction geçici olarak askıya alınır."),
    MANDATORY("tx-mandatory", "Propagation MANDATORY", "30", "TransactionExamples", "Transaction yoksa hata verir."),
    NEVER("tx-never", "Propagation NEVER", "30", "TransactionExamples", "Transaction varsa hata verir."),
    NESTED_JPA("tx-nested-jpa", "NESTED: JPA Sınırlaması", "31", "TransactionExamples", "Varsayılan JpaTransactionManager nested transaction desteklemez."),
    NESTED_JDBC("tx-nested-jdbc", "NESTED: JDBC Savepoint", "31", "TransactionExamples", "Inner savepoint rollback, outer commit."),
    READONLY("tx-read-only", "readOnly", "32", "TransactionSteps", "Hibernate dirty checking optimizasyonunu DB'den doğrula."),
    TIMEOUT("tx-timeout", "Transaction Timeout", "33", "TransactionSteps", "Bir saniyelik deadline sonraki DB erişiminde kontrol edilir."),
    CHECKED("tx-checked-default", "Checked Exception: Default", "34", "TransactionSteps", "Checked exception varsayılan olarak commit eder."),
    ROLLBACK_FOR("tx-rollback-for", "Checked Exception: rollbackFor", "34", "TransactionSteps", "rollbackFor ile checked exception rollback olur."),
    OSIV("open-in-view", "Sipariş detay API · open-in-view=false", "29", "FetchExamples", "Transaction'sız DTO mapping gerçek HTTP isteğinde LazyInitializationException; doğru @Transactional servis DTO ile 200 döndürür.");

    public final String id, title, slides, source, explanation;
    DemoCase(String id, String title, String slides, String source, String explanation) {
        this.id = id; this.title = title; this.slides = slides; this.source = source; this.explanation = explanation;
    }
    public record Description(String id, String title, String slides, String source, String explanation) {}
    public Description description() { return new Description(id, title, slides, source + ".java", explanation); }
    public static DemoCase byId(String id) {
        for (var demo : values()) if (demo.id.equals(id)) return demo;
        throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Bilinmeyen case: " + id);
    }
}
