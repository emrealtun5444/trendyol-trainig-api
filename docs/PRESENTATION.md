# Sunum rehberi

Kaynak PDF: `spring-data-jpa-v2.pdf`, 36 sayfa. Bu rehber PDF'yi değiştirmez; kod gösterimi ve gerekli anlatıcı notlarını sağlar.

## Önerilen akış

1. Uygulamayı `./mvnw spring-boot:run` ile aç. <http://localhost:8080/> üzerinde bir senaryo seç. **1 · Entity'yi incele** ekranında annotation'ları göster; **Senaryo kodunu göster** ile **2 · Kodu karşılaştır** adımına geç. Kırmızı ✕ satırlar sorunu, yeşil ✓ satırlar düzeltmeyi gösterir. **Karşılaştırmayı çalıştır** iki tarafı H2 üzerinde çalıştırır ve otomatik **3 · Canlı sonucu gör** adımını açar. **Sunum ayarları** açıklama/yazı boyutu kontrolünü, **Ek gösterimler** tek örnek ve beşli fetch karşılaştırmasını içerir. Tema slaytların açık gri/turuncu/yeşil paletini kullanır.
   Batch'te `DemoOrder` ve `BatchOrder` üzerindeki `@BatchSize(3)`; orphanRemoval'da `NoCascadeParent` ve `DemoOrder`; kalıtımda base/subclass; ID stratejisinde `DemoIdentityRow` ve `DemoCustomer` karşılaştırılır. JOIN FETCH gibi örneklerde aynı entity mapping'inin sorgu tarafından farklı yüklenmesi özellikle açıklanır.
2. Fetch bölümünde **Ek gösterimler → 5 fetch yöntemini karşılaştır**: SELECT **7**, `@BatchSize(3)` **3**, SUBSELECT **2**, JOIN FETCH **1**, EntityGraph **1** SELECT üretir. Hepsi aynı 6 sipariş / 18 kalemi gerçek servis → repository → DTO akışında okur. **Kodu karşılaştır** ekranındaki **Repository katmanı** bölümünde N+1'in `findAllByOrderById()` sorgusuyla `findAllWithItems()` üzerindeki `@Query` / `JOIN FETCH` tanımını göster; EntityGraph, projection ve Page/Slice senaryolarında da çağrılan repository metodu bu bölümde görünür. Ortak repository kodu mavidir: transaction veya entity mapping'i farkını ayrıca anlat. `fetch-lazy` sipariş detayı servisinin `@Transactional(readOnly=true)` ile DTO mapping yapmasını gösterir. Hatalı servis annotation olmadan repository'den dönen entity'nin kalemlerine erişir; OSIV kapalı olduğundan gerçek LazyInitializationException oluşur. EAGER örneği yalnızca id/status gereken sipariş başlık ekranında gereksiz kalem sorgularını gösterir.
3. Projection'da seçilen kolonları; Page/Slice'ta COUNT farkını; specification'da birleştirilen predicate ve JOIN'i göster.
4. Cascade ve lifecycle'da çıktıdaki boolean değerlerle gerçekten silinen, korunan ve managed/detached kalan nesneleri anlat. Her case sonrasında veri eski haline döner.
5. Kalıtımda `InheritanceModels.java` dosyasını aç; SINGLE_TABLE discriminator, JOINED JOIN ve TABLE_PER_CLASS UNION SQL'lerini karşılaştır.
6. Batch bölümünde `batch-sequence` ve `batch-identity` örneklerini çalıştır. SQL sayısı yanında gerçek JDBC batch sayısını göster. Sequence ile flush/clear, persistence context'i sınırlı tutar.
7. Cache bölümünde müşteri ID'siyle iki repository okumasını karşılaştır: tek @Transactional servis çağrısında **1 SELECT**, servis transaction'ı olmadan **2 SELECT**. Ürün detayında ayrı @Transactional servis çağrıları arasında Hibernate L2 cache hit'ini göster. ID'ler demo girdisidir; business servisinde ID keşif sorgusu veya manuel clear yoktur.
8. Transaction bölümünde REQUIRED, REQUIRES_NEW, checked-default ve rollbackFor ile commit sonrası row count'larını karşılaştır. `TransactionSteps` ayrı Spring bean'idir: annotation'lar proxy üzerinden çağrılır.

## Slaytlar için düzeltme ve anlatıcı notları

- **3, LAZY/EAGER:** Bunlar yükleme zamanını tanımlar. EAGER tek JOIN veya tek SQL garantisi değildir. ManyToOne/OneToOne varsayılan EAGER, koleksiyonlar varsayılan LAZY'dir. LAZY çoğu to-one ilişkide bir hint'tir; inverse OneToOne için bytecode enhancement veya provider'a bağlı ek SELECT gerekebilir. “Yalnızca owner lazy olabilir” genel bir JPA kuralı değildir.
- **4–8, FetchMode:** `BATCH` bir `FetchMode` enum değeri değildir. `@BatchSize` veya `hibernate.default_batch_fetch_size` ile SELECT yüklemesini gruplar. SUBSELECT, bir ana sonuç kümesine ait koleksiyonları ikinci sorguda yükler; genellikle parent başına sorgu çıkarmaz. `@Fetch(JOIN)` mapping'i entity lookup'ta görülür; JPQL için açık `JOIN FETCH` veya EntityGraph tercih et. JOIN tipi ilişki ve query'ye göre INNER/LEFT olabilir.
- **11, Projection:** DTO projection da yalnızca ihtiyaç duyulan kolonları seçebilir; “class projection daha yavaştır” genel bir sonuç değildir. Native scalar/projection sorgusu ile entity hydration maliyetini ayır.
- **12, Pagination:** JOIN satırlarına LIMIT uygulamak parent sayısını sınırlamaz: hatalı native JOIN örneğinde LIMIT 2 yalnızca tek siparişin iki kalemini getirir. Doğru örnek ID sayfalama + fetch ile iki sipariş ve altı kalem getirir. JPQL collection JOIN FETCH pagination bazı Hibernate sürümlerinde bellekte yapılır veya hata verir; yeni sürümler sorguyu SQL'de optimize edebilir. `fail_on_pagination_over_collection_fetch=true` yalnızca provider'ın bellekte pagination yaptığı koşulları hedefler. Page COUNT gerektirebilir; Slice genelde `size+1` kayıtla çalışır. Bu fixture'da Page kesin COUNT üretir.
- **13, Specification:** Criteria API kullanılınca bütün alan adları kendiliğinden compile-time safe olmaz. Örnekteki `root.get("status")` string tabanlıdır; compile-time alan güvenliği için generated static metamodel kullanılabilir.
- **14, Cascade:** REMOVE, `remove()` sırasında silmeyi yayar; detach sırasında silmez. ALL = PERSIST, MERGE, REMOVE, REFRESH, DETACH. `orphanRemoval`, parent kaldırılmadan koleksiyondan çıkarılan child'ın silinmesini sağlar. ManyToMany'de ortak tag gibi kayıtlar için REMOVE yaymak uygun değildir.
- **20–24, Lifecycle:** Modern JPA örnekleri `persist/find/merge/remove` kullanır. `merge()` yeni managed kopyayı döndürür; verilen nesne detached kalır. `remove()` sonrasında `EntityManager.contains()` false döner; nesne silinmek üzere işaretlidir. Dirty checking yalnızca managed ve yazılabilir nesneleri izler.
- **25, Batch:** `saveAll()` tek başına batching garantisi değildir. ID stratejisi, JDBC batch size ve flush düzeni birlikte önemlidir. SEQUENCE her DB'de bulunmaz; H2 ve PostgreSQL destekler. IDENTITY insert'leri bu Hibernate örneğinde batch'e girmez. Prepared SQL sayısıyla executeBatch/round trip sayısı aynı şey değildir.
- **26–27, Cache:** Spring `@Cacheable`, Hibernate L2 cache ve query cache farklı katmanlardır. Bu demo Hibernate `@Cache` + JCache + Caffeine ile gerçek L2 cache kurar. Query cache kapalıdır. Örnek tek JVM içindedir; dağıtık cache davranışı ölçmez. “Redis var” demek Hibernate L2 cache'in otomatik etkin olduğu anlamına gelmez.
- **28, Index:** H2 EXPLAIN planı canlı indeks kullanımını anlatmak içindir; PostgreSQL'e ait performans iddiası değildir. PostgreSQL'de bağımsız bir bitmap index tipi yoktur; bitmap index scan bir execution plan işlemidir. Hash index temelde equality içindir; bütün IN sorgularını otomatik hızlandırdığı söylenemez. B-tree'de LIKE faydası pattern/collation/operator class'a bağlıdır; `%aranan%` normal B-tree'nin tipik kullanım alanı değildir. Küçük veri üzerinde optimizer table scan seçebilir.
- **29–31, Propagation:** Self-invocation (`this.method()`) Spring transaction proxy'sini geçmez. REQUIRES_NEW ek connection gerektirir. JPA'nın persistence context'i JDBC savepoint rollback'iyle geri alınmaz. Varsayılan JpaTransactionManager NESTED'i reddeder; çalışan NESTED örneği DataSourceTransactionManager + JDBC savepoint kullanır. NESTED davranışı, manager ve driver desteğine bağlıdır.
- **32, readOnly:** Bir optimizasyon/hint'tir; evrensel bir yazma yasağı değildir. Demo Hibernate'in read-only entity dirty checking davranışını gösterir. Driver/DB transaction read-only desteği ayrı bir katmandır. Kilit kullanılmaması veya tüm yazmaların reddi garanti edilmez.
- **33, Timeout:** Her Java işlemini deadline anında kesen bir sayaç değildir. Demo deadline geçtikten sonraki DB erişiminde kontrolü gösterir; sürücü ve transaction manager uygulaması farklı olabilir.
- **34, rollbackFor:** RuntimeException/Error varsayılan rollback, checked exception varsayılan commit üretir. `rollbackFor` checked exception için rollback'i seçer. Örnek committed row count'ını işlem tamamlandıktan sonra kontrol eder, ardından kendi audit kayıtlarını temizler.
- **open-in-view:** Ana ve demo konfigürasyonu `open-in-view=false` kullanır. Hatalı sipariş detayı servisi @Transactional değildir: repository.findById transaction'ı kapanır, DTO mapping lazy kalemlere erişince doğal LazyInitializationException oluşur. `clear/detach/initialize` ile hata üretilmez. `/api/presentation/orders/{id}/without-transaction` gerçek HTTP 500 ProblemDetail döndürür; doğru `/api/presentation/orders/{id}` ve `/with-items` servis içi DTO mapping ile 200 döndürür.

## Case → slayt → kaynak

Her case `POST /api/demo/cases/{id}` ile çalışır. Karşılaştırma için `POST /api/demo/cases/{id}/comparison`, kaynak kodu ve bağlam için `GET /api/demo/lessons/{id}` kullanılır. Beklenen hatalar yalnızca tanımlı exception türüyle eşleşirse öğretici sonuç olarak gösterilir; beklenmeyen uygulama hataları gizlenmez. Her konunun hatalı/doğru metot bağlantısı [DemoLessons.java](../src/main/java/com/trendyol/trainingapi/presentation/DemoLessons.java) içinde; ek hatalı kullanımlar [PitfallExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/PitfallExamples.java) içinde bulunur. Aşağıdaki kaynaklar `src/main/java/com/trendyol/trainingapi/presentation/` altında bulunur.

| Case | Konu | Slayt | Kaynak |
|---|---|---|---|
| `fetch-lazy` | Fetch Type: LAZY | 3 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `fetch-eager` | Fetch Type: EAGER | 3 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `fetch-select` | FetchMode.SELECT / N+1 | 4–5, 10 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `fetch-batch` | @BatchSize(3) | 6, 10 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `fetch-subselect` | FetchMode.SUBSELECT | 7, 10 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `fetch-join-mapping` | @Fetch(JOIN) | 8 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `fetch-join` | JPQL JOIN FETCH | 8–10 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `entity-graph` | EntityGraph | 9–10 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |
| `projection-interface` | Interface Projection | 11 | [QueryExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/QueryExamples.java) |
| `projection-record` | Class / Record Projection | 11 | [QueryExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/QueryExamples.java) |
| `pagination-page` | Page + COUNT | 12 | [QueryExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/QueryExamples.java) |
| `pagination-slice` | Slice | 12 | [QueryExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/QueryExamples.java) |
| `pagination-collection` | Collection Fetch + Pagination | 12 | [QueryExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/QueryExamples.java) |
| `specification` | Specifications + JOIN | 13 | [QueryExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/QueryExamples.java) |
| `native-query` | Native SQL | 13 | [QueryExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/QueryExamples.java) |
| `cascade-persist` | Cascade PERSIST | 14 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `cascade-merge` | Cascade MERGE | 14 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `cascade-remove` | Cascade REMOVE | 14 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `cascade-all` | Cascade ALL / REFRESH / DETACH | 14 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `orphan-removal` | orphanRemoval | 14 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `relationships` | JPA Relationships | 15 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `inheritance-mapped-superclass` | MappedSuperclass | 16 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `inheritance-single-table` | SINGLE_TABLE | 17 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `inheritance-joined` | JOINED | 18 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `inheritance-table-per-class` | TABLE_PER_CLASS | 19 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `entity-lifecycle` | Hibernate Lifecycle / Dirty Checking | 20–24 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `batch-sequence` | SEQUENCE + Batch Insert | 25 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `batch-identity` | IDENTITY + Insert | 25 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `cache-first-level` | Müşteri servisi / First Level Cache | 26 | [CustomerReadService.java](../src/main/java/com/trendyol/trainingapi/presentation/CustomerReadService.java) |
| `cache-second-level` | Second Level Cache | 27 | [CacheExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/CacheExamples.java) |
| `index-strategy` | Composite Index / EXPLAIN | 28 | [EntityExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/EntityExamples.java) |
| `tx-required` | Propagation REQUIRED | 30 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-requires-new` | Propagation REQUIRES_NEW | 30 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-supports` | Propagation SUPPORTS | 30 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-not-supported` | Propagation NOT_SUPPORTED | 30 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-mandatory` | Propagation MANDATORY | 30 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-never` | Propagation NEVER | 30 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-nested-jpa` | NESTED: JPA Sınırlaması | 31 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-nested-jdbc` | NESTED: JDBC Savepoint | 31 | [TransactionExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionExamples.java) |
| `tx-read-only` | readOnly | 32 | [TransactionSteps.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionSteps.java) |
| `tx-timeout` | Transaction Timeout | 33 | [TransactionSteps.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionSteps.java) |
| `tx-checked-default` | Checked Exception: Default | 34 | [TransactionSteps.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionSteps.java) |
| `tx-rollback-for` | Checked Exception: rollbackFor | 34 | [TransactionSteps.java](../src/main/java/com/trendyol/trainingapi/presentation/TransactionSteps.java) |
| `open-in-view` | open-in-view=false | 29 | [FetchExamples.java](../src/main/java/com/trendyol/trainingapi/presentation/FetchExamples.java) |

