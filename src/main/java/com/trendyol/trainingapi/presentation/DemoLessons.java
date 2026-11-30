package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.lang.reflect.InvocationTargetException;

/** The same method reference supplies the displayed snippet and the executable comparison. */
@Service @Profile("demo") @RequiredArgsConstructor
public class DemoLessons {
    private final FetchExamples fetch;
    private final QueryExamples query;
    private final EntityExamples entities;
    private final CacheExamples cache;
    private final TransactionExamples tx;
    private final TransactionSteps steps;
    private final PitfallExamples pitfalls;
    private final DemoSources sources;
    private final DemoEntityDesigns entityDesigns;
    private final DemoHighlights highlights;
    private final DemoFixtureIds fixtureIds;
    private final CustomerReadService customerReads;
    private final DemoRepositoryCodes repositoryCodes;
    private final DemoCodeDetails codeDetails;
    private final DemoTableDesigns tableDesigns;

    public record Action(Object bean, String method, boolean outerTransaction, Class<? extends RuntimeException> expectedException, Object[] arguments) {
        public Action(Object bean, String method, boolean outerTransaction, Class<? extends RuntimeException> expectedException) { this(bean, method, outerTransaction, expectedException, new Object[0]); }
        public String file() { return AopUtils.getTargetClass(bean).getSimpleName() + ".java"; }
        public Object invoke() {
            try {
                var target = java.util.Arrays.stream(AopUtils.getTargetClass(bean).getMethods())
                        .filter(candidate -> candidate.getName().equals(method) && candidate.getParameterCount() == arguments.length).findFirst().orElseThrow();
                return target.invoke(bean, arguments);
            }
            catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException runtime) throw runtime;
                throw new IllegalStateException(e.getCause());
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
    }
    public record Lesson(String context, String pitfall, String recommendation, Action bad, Action good) {}
    public record Description(DemoCase.Description demo, String context, String pitfall, String recommendation,
                              DemoSources.Snippet bad, DemoSources.Snippet good, DemoEntityDesigns.Description entities, java.util.List<String> relatedFiles,
                              DemoRepositoryCodes.Layer repositories, DemoCodeDetails.Details details, DemoTableDesigns.Design tables) {}
    public Description describe(DemoCase demo) {
        var lesson = lesson(demo);
        return new Description(demo.description(), lesson.context(), lesson.pitfall(), lesson.recommendation(),
                highlights.method(sources.method(lesson.bad().file(), lesson.bad().method()), lesson.pitfall()),
                highlights.method(sources.method(lesson.good().file(), lesson.good().method()), lesson.recommendation()),
                highlights.entities(demo, entityDesigns.describe(demo)), relatedFiles(demo), repositoryCodes.describe(demo), codeDetails.describe(demo), tableDesigns.describe(demo));
    }
    private java.util.List<String> relatedFiles(DemoCase demo) {
        return switch (demo) {
            case LAZY, OSIV -> java.util.List.of("DemoOrderRepository.java", "OrderCard.java", "PresentationOrderController.java");
            case EAGER -> java.util.List.of("EagerOrderRepository.java", "DemoOrderRepository.java", "OrderSummary.java");
            case BATCH -> java.util.List.of("BatchOrderRepository.java", "DemoOrderRepository.java", "OrderCard.java");
            case SUBSELECT -> java.util.List.of("SubselectOrderRepository.java", "DemoOrderRepository.java", "OrderCard.java");
            case JOIN_MAPPING -> java.util.List.of("JoinOrderRepository.java", "DemoOrderRepository.java");
            case SELECT, JOIN_FETCH, GRAPH -> java.util.List.of("DemoOrderRepository.java", "OrderCard.java", "OrderListResult.java");
            case INTERFACE, NATIVE -> java.util.List.of("DemoOrderRepository.java", "OrderView.java", "OrderSummary.java");
            case RECORD, PAGE, SLICE, COLLECTION_PAGE, SPEC -> java.util.List.of("DemoOrderRepository.java", "OrderSummary.java");
            case REQUIRED, REQUIRES_NEW, SUPPORTS, NOT_SUPPORTED, MANDATORY, NEVER, READONLY, TIMEOUT, CHECKED, ROLLBACK_FOR -> java.util.List.of("TransactionFlowService.java", "TransactionSteps.java", "TransactionExamples.java");
            case NESTED_JPA, NESTED_JDBC -> java.util.List.of("TransactionFlowService.java", "TransactionSteps.java", "JdbcNestedService.java", "JdbcTransactionSteps.java", "DemoConfiguration.java");
            case L1 -> java.util.List.of("DemoCustomerRepository.java");
            case L2 -> java.util.List.of("ProductReadService.java", "DemoProductRepository.java");
            default -> java.util.List.of();
        };
    }
    private Action inside(Object bean, String method) {
        boolean annotatedRead = java.util.Arrays.stream(AopUtils.getTargetClass(bean).getMethods()).filter(m -> m.getName().equals(method))
                .map(m -> m.getAnnotation(org.springframework.transaction.annotation.Transactional.class)).anyMatch(tx -> tx != null && tx.readOnly());
        return new Action(bean, method, !annotatedRead, null);
    }
    private Action readOrder(Object bean, String method) { return new Action(bean, method, false, null, new Object[]{fixtureIds.getOrderId()}); }
    private Action outside(Object bean, String method) { return new Action(bean, method, false, null); }
    private Action fails(Object bean, String method, boolean inside, Class<? extends RuntimeException> exception) {
        return new Action(bean, method, inside, exception);
    }
    private Lesson pair(String context, String pitfall, String recommendation, Action bad, Action good) {
        return new Lesson(context, pitfall, recommendation, bad, good);
    }
    public Lesson lesson(DemoCase demo) {
        return switch (demo) {
            case LAZY, OSIV -> pair("Müşteri sipariş detayını açıyor; API kalemleri DTO olarak döndürecek. open-in-view=false.",
                    "Serviste transaction yok: repository.findById döndükten sonra transaction kapanır; DTO mapping lazy kalemlere erişince gerçek LazyInitializationException oluşur.",
                    demo == DemoCase.LAZY ? "@Transactional(readOnly = true) servis sınırı içinde siparişi oku ve DTO'ya çevir." : "@Transactional(readOnly = true) + ihtiyaca uygun fetch sorgusu ile DTO'yu servis içinde tamamla; web katmanında açık persistence context gerekmez.",
                    new Action(pitfalls, "orderDetailWithoutTransaction", false, org.hibernate.LazyInitializationException.class, new Object[]{fixtureIds.getOrderId()}),
                    readOrder(fetch, demo == DemoCase.LAZY ? "orderDetail" : "orderDetailWithFetchPlan"));
            case EAGER -> pair("Ekran yalnızca sipariş id/status alanlarına ihtiyaç duyuyor.", "EAGER ile gereksiz 18 kalem yüklenir; tek SQL garantisi yoktur.",
                    "İhtiyaç duyulan iki alanı DTO projection ile seç.", inside(fetch, "orderHeadersWithEagerMapping"), inside(query, "recordProjection"));
            case SELECT, JOIN_FETCH, GRAPH -> pair("Altı siparişin tüm kalemlerini okumak.", "Parent sorgusu sonrası altı ayrı collection SELECT: N+1.",
                    demo == DemoCase.GRAPH ? "Repository'de EntityGraph ile fetch planını belirle." : "JOIN FETCH ile ihtiyaç duyulan koleksiyonu tek sorguda getir.",
                    inside(fetch, "orderListWithoutFetchPlan"), inside(fetch, demo == DemoCase.GRAPH ? "orderListUsingEntityGraph" : "orderListWithItems"));
            case BATCH -> pair("Altı koleksiyonu SELECT ile okurken round trip'leri azaltmak.", "Her koleksiyon için ayrı SELECT çalışır.", "@BatchSize(3) ile altı koleksiyonu iki SELECT grubunda yükle.", inside(fetch, "orderListWithoutFetchPlan"), inside(fetch, "orderListWithBatch"));
            case SUBSELECT -> pair("Aynı parent sonuç kümesine ait tüm kalemleri okumak.", "Parent başına SELECT çalıştırmak N+1 üretir.", "SUBSELECT ile parent sonuç kümesinin koleksiyonlarını ikinci sorguda getir.", inside(fetch, "orderListWithoutFetchPlan"), inside(fetch, "orderListWithSubselect"));
            case JOIN_MAPPING -> pair("Operasyon ekranı sipariş ID'siyle müşteri bilgisini açıyor.", "LAZY müşteri erişimi servis transaction'ı içinde ek SELECT üretir.", "@Transactional(readOnly = true) servisinde JOIN mapping'iyle müşteri bilgisini birlikte oku ve response döndür.", readOrder(pitfalls, "customerWithSecondarySelect"), readOrder(fetch, "orderCustomerHeader"));
            case INTERFACE, RECORD -> pair("Yalnızca id/status döndüren bir liste ekranı.", "Tam entity yükleyip iki alanını kullanmak gereksiz kolon hydration'ı yapar.", "Interface veya record projection ile yalnızca kullanılan kolonları seç.",
                    inside(pitfalls, demo == DemoCase.INTERFACE ? "fullEntitiesForProjection" : "fullEntitiesForRecord"), inside(query, demo == DemoCase.INTERFACE ? "interfaceProjection" : "recordProjection"));
            case PAGE -> pair("İlk iki siparişi ve toplam kayıt sayısını göstermek.", "Tüm satırları yükleyip subList ile bellekte sayfalamak ölçeklenmez.", "Pageable ile LIMIT/OFFSET ve COUNT veritabanında çalışır.", inside(pitfalls, "inMemoryPagination"), inside(query, "page"));
            case SLICE -> pair("Ekran toplam sayıyı kullanmıyor; yalnızca sonraki sayfa var mı diye bakıyor.", "Page gereksiz COUNT çalıştırır; bu kullanımda ek maliyettir.", "Slice size+1 kayıt ile hasNext hesaplar. Toplam sayı gerekiyorsa Page doğrudur.", inside(query, "page"), inside(query, "slice"));
            case COLLECTION_PAGE -> pair("Koleksiyonlarıyla birlikte iki parent siparişi sayfalamak.", "JOIN satırlarına LIMIT 2 uygulamak iki sipariş yerine tek siparişin iki kalemini döndürür.", "Önce parent ID'lerini sayfala, sonra ilişkileri bu ID'lerle fetch et. JPQL JOIN FETCH pagination davranışı Hibernate sürümüne ve SQL optimizasyonuna bağlıdır.", inside(pitfalls, "paginateCollectionFetch"), inside(query, "collectionPage"));
            case SPEC -> pair("CREATED ve customer2@example.com kriterlerinin ikisi de sağlanmalı.", "İkinci specification'ı atamak ilk kriteri kaybeder ve SHIPPED sipariş döndürür.", "and() ile birleştir: bu fixture'da doğru sonuç sıfır kayıttır.", inside(pitfalls, "overwriteSpecification"), inside(pitfalls, "composeSpecifications"));
            case NATIVE -> pair("Native SQL'e metin filtre değeri vermek.", "Metni SQL'e eklemek sabit demo input'u ile bile WHERE koşulunu değiştirir.", "Aynı değeri parametre olarak bağla; metin SQL olarak çalışmaz.", inside(pitfalls, "concatenateNativeInput"), inside(pitfalls, "bindNativeInput"));
            case CASCADE_PERSIST -> pair("Parent persist edildiğinde yeni child da kaydedilmeli.", "Cascade PERSIST veya açık child persist yoksa transient child kaydedilmez.", "Aggregate sınırı içinde PERSIST/ALL ile parent ve child'ı birlikte kaydet.", fails(pitfalls, "persistWithoutCascade", true, org.hibernate.TransientObjectException.class), inside(entities, "cascadePersist"));
            case CASCADE_MERGE -> pair("Detached parent graph'ındaki child değişikliğini taşımak.", "MERGE cascade yokken child değişikliği kaybolur.", "Cascade MERGE kullan ve merge'in döndürdüğü managed kopyayla çalış.", inside(pitfalls, "mergeWithoutCascade"), inside(entities, "cascadeMerge"));
            case CASCADE_REMOVE -> pair("Parent'a özel child kayıtlarını parent ile birlikte silmek.", "Cascade REMOVE olmadığında parent silinse bile child kalır.", "Sahip olunan child'a REMOVE yay; paylaşılan tag'i koru.", inside(pitfalls, "removeWithoutCascade"), inside(entities, "cascadeRemove"));
            case CASCADE_ALL -> pair("Altı sipariş tarafından paylaşılan bir tag var.", "Paylaşılan kaydı child gibi silmek diğer ilişkileri bozar; FK bunu engeller.", "ALL'ı sahip olunan child/adres için kullan; ortak tag'lere REMOVE yayma.", fails(pitfalls, "deleteSharedTag", true, org.hibernate.exception.ConstraintViolationException.class), inside(entities, "cascadeAll"));
            case ORPHAN -> pair("Parent koleksiyonundan çıkarılan child artık yaşamamalı.", "orphanRemoval olmadan link kaldırılır ama child satırı kalır.", "orphanRemoval=true ile koleksiyondan çıkarılan child silinir.", inside(pitfalls, "unlinkWithoutOrphanRemoval"), inside(entities, "orphanRemoval"));
            case RELATIONSHIPS -> pair("Bidirectional OneToMany/ManyToOne ilişkisi oluşturmak.", "Yalnızca inverse listeyi değiştirmek owning-side FK'yi kurmaz.", "addItem gibi bir yardımcıyla iki tarafı birlikte güncelle. Diğer ilişkiler için DemoOrder mapping'ini aç.", inside(pitfalls, "updateOnlyInverseSide"), inside(pitfalls, "updateBothRelationshipSides"));
            case MAPPED -> pair("Ortak audit alanlarını MappedSuperclass'tan miras almak.", "MappedSuperclass kendi başına entity değildir; HQL ile sorgulanamaz.", "Concrete entity'yi sorgula; ortak alanlar onun tablosundadır.", fails(pitfalls, "queryMappedSuperclass", true, org.hibernate.query.sqm.UnknownEntityException.class), inside(entities, "mappedSuperclass"));
            case SINGLE -> pair("SINGLE_TABLE hierarchy'deki card payment'ı okumak.", "Subclass için ayrı tablo var sanmak table-not-found üretir.", "Entity sorgusunu kullan; subclass discriminator ile aynı tablodadır.", fails(pitfalls, "assumeSingleTableHasSubclassTable", true, org.hibernate.exception.SQLGrammarException.class), inside(entities, "singleTable"));
            case JOINED -> pair("JOINED hierarchy'de base amount ve subclass alanlarını birlikte okumak.", "Yalnızca subclass tablosunu okumak base amount alanını getirmez.", "Polimorfik entity sorgusu parent/subclass tablolarını JOIN ile birleştirir.", inside(pitfalls, "readOnlyJoinedSubclassTable"), inside(pitfalls, "readJoinedHierarchy"));
            case TABLE -> pair("TABLE_PER_CLASS hierarchy'nin tüm payment'larını okumak.", "Yalnızca base tabloyu okumak subclass satırlarını kaçırır.", "Polimorfik HQL sorgusu UNION ALL ile tüm concrete tabloları okur. Stratejinin kendisi hatalı değildir.", inside(pitfalls, "readOnlyTablePerClassBase"), inside(entities, "tablePerClass"));
            case LIFECYCLE -> pair("Detached entity'nin değişikliklerini veritabanına yazmak.", "Detached nesneyi değiştirmek dirty checking'i tetiklemez.", "merge() sonucundaki managed kopyayla çalış; lifecycle örneği tüm durumları gösterir.", inside(pitfalls, "mutateDetachedEntity"), inside(entities, "lifecycle"));
            case SEQUENCE -> pair("SEQUENCE ile 60 insert'i batch halinde çalıştırmak.", "Her insert sonrası flush yapmak 60 tek-satırlı batch oluşturur.", "batch_size=20 ile her 20 satırda flush/clear yap.", inside(pitfalls, "flushEveryInsert"), inside(entities, "sequenceBatch"));
            case IDENTITY -> pair("20 insert için Hibernate JDBC batching beklemek.", "IDENTITY kimliği için INSERT hemen çalışır; insert batching oluşmaz.", "Sequence destekleyen H2'de SEQUENCE ile aynı 20 satırı batch'le. IDENTITY her durumda yanlış bir seçim değildir.", inside(entities, "identityInsert"), inside(pitfalls, "sequenceInsteadOfIdentity"));
            case L1 -> pair("Müşteri bilgisi aynı servis işlemi içinde iki kez gerekiyor.", "Serviste transaction yoksa her repository çağrısı kendi persistence context'ini açıp kapatır; iki SELECT çalışır.", "@Transactional(readOnly = true) servis metodu iki okumayı aynı persistence context'te tutar; ikinci find veritabanına gitmez.",
                    new Action(customerReads, "readTwiceWithoutServiceTransaction", false, null, new Object[]{fixtureIds.getCustomerId()}),
                    new Action(customerReads, "readTwice", false, null, new Object[]{fixtureIds.getCustomerId()}));
            case L2 -> pair("Ürün detayına peş peşe iki istek geliyor; her servis çağrısı kendi transaction'ında DTO döndürüyor.", "Her istek öncesi cache invalidation yapmak iki entity SELECT gerektirir.", "Ürün servisindeki @Transactional(readOnly = true) çağrıları birbirinden bağımsızdır; ikinci istek Hibernate L2 cache'den okur.", outside(cache, "evictBeforeEveryRead"), outside(cache, "secondLevelCache"));
            case INDEX -> pair("(customer_id, status) indeksinden yararlanacak predicate kurmak.", "İndeksli customer_id kolonuna CAST uygulamak normal B-tree erişimini zorlaştırır.", "Kolonu kendi tipiyle doğrudan filtrele; H2 EXPLAIN planlarını karşılaştır. Küçük veride plan seçimi değişebilir.", inside(pitfalls, "functionOnIndexedColumn"), inside(pitfalls, "indexPrefixPredicate"));
            case REQUIRED -> pair("Parent ve child yazımları atomik olmalı.", "REQUIRES_NEW child commit'i outer rollback sonrasında kalır.", "REQUIRED ile aynı transaction'a katıl; tüm yazımlar birlikte rollback olur.", outside(tx, "requiresNew"), outside(tx, "required"));
            case REQUIRES_NEW -> pair("Audit kaydı outer işlem rollback olsa da kalmalı.", "REQUIRED audit'i outer rollback ile siler.", "REQUIRES_NEW audit'i bağımsız commit eder; ek connection gerekir.", outside(tx, "required"), outside(tx, "requiresNew"));
            case SUPPORTS -> pair("SUPPORTS çağrısı dışarıda yeni bir write transaction oluştursun sanmak.", "SUPPORTS transaction yoksa oluşturmaz; JPA persist hata verir.", "SUPPORTS'ü opsiyonel read context'i için kullan; yazım gerekiyorsa REQUIRED ile transaction aç.", fails(tx, "supportsCannotStartWriteTransaction", false, jakarta.persistence.TransactionRequiredException.class), outside(tx, "supports"));
            case NOT_SUPPORTED -> pair("NOT_SUPPORTED içindeki yazım outer rollback'e katılsın sanmak.", "Transaction askıya alınır; JDBC autocommit yazımı outer rollback'ten sonra kalır.", "Transaction dışında çalışması gereken read/işlem için kullan; atomik yazım gerekiyorsa REQUIRED seç.", outside(tx, "writeWhileTransactionSuspended"), outside(tx, "notSupported"));
            case MANDATORY -> pair("MANDATORY metot yalnızca mevcut transaction içinde çağrılmalı.", "Transaction yokken çağrı IllegalTransactionStateException üretir.", "Çağıran transaction'ı başlatsın; MANDATORY ona katılsın.", fails(tx, "mandatoryWithoutTransaction", false, org.springframework.transaction.IllegalTransactionStateException.class), outside(tx, "mandatoryWithTransaction"));
            case NEVER -> pair("NEVER metot transaction içinde çalışmamalı.", "Mevcut transaction içinden çağırmak hata üretir.", "Transaction dışından çağır; gerekiyorsa NOT_SUPPORTED ile bilinçli askıya alma kullan.", fails(tx, "neverInsideTransaction", false, org.springframework.transaction.IllegalTransactionStateException.class), outside(tx, "neverOutsideTransaction"));
            case NESTED_JPA, NESTED_JDBC -> pair("Inner işlemi savepoint'e geri alıp outer işlemi commit etmek.",
                    demo == DemoCase.NESTED_JPA ? "Varsayılan JpaTransactionManager NESTED'i desteklemez." : "REQUIRES_NEW savepoint değildir: bağımsız commit outer rollback ile geri alınmaz.",
                    "JDBC + DataSourceTransactionManager NESTED ile inner rollback, outer commit gösterilir; JPA state savepoint ile geri alınmaz.", outside(tx, demo == DemoCase.NESTED_JPA ? "nestedJpa" : "requiresNew"), outside(tx, "nestedJdbc"));
            case READONLY -> pair("Müşteri profil adını güncellemek.", "@Transactional(readOnly = true) altında managed entity değişikliği yazılmaz; readOnly evrensel yazma yasağı değildir.",
                    "Güncelleme servisinde normal @Transactional kullan. Managed entity dirty checking ile yazılır; fazladan save/initialize gerekmez.",
                    new Action(steps, "readOnly", false, null, new Object[]{fixtureIds.getCustomerId()}),
                    new Action(steps, "readWrite", true, null, new Object[]{fixtureIds.getCustomerId(), "Güncel müşteri adı"}));
            case TIMEOUT -> pair("timeout=1 çalışan Java kodunu bir saniyede keser sanmak.", "Thread.sleep deadline sonrasında da tamamlanır; timeout thread interrupt değildir.", "Sonraki DB erişimi transaction deadline'ını denetler ve timeout üretir.", outside(steps, "timeoutDoesNotInterruptJava"), outside(tx, "timeout"));
            case CHECKED, ROLLBACK_FOR -> pair("Checked exception oluşunca yazımın rollback olması gerekiyor.", "Varsayılan @Transactional checked exception sonrasında commit eder.", "rollbackFor ile checked exception'ı rollback kuralına ekle; commit sonrası row count'ları kontrol edilir.", outside(tx, "checkedDefault"), outside(tx, "rollbackFor"));
        };
    }
}
