# Spring Data JPA & Transaction Management — canlı sunum

Java 25 ve Spring Boot **4.2.0** (Spring Framework 7.1, Hibernate 7.4) ile PDF'deki konular için **44 örnek ve her biri için çalıştırılabilir hatalı/doğru karşılaştırma**. Varsayılan `demo` profili H2 kullanır; Docker, PostgreSQL ve Redis gerekmez.

## Başlatma

Terminalde ve IDE'de **JDK 25** seçili olmalı. `java -version` kadar `./mvnw -version` çıktısını da kontrol et: Maven başka bir JDK kullanıyor olabilir. İlk build için internet bağlantısı gerekir; bağımlılıklar indikten sonra Maven `-o` ile çevrimdışı çalışabilir.

```bash
./mvnw spring-boot:run
```

- Demo: <http://localhost:8080/> — soldan konu seç. Sunum akışı **1. Entity tasarımı → 2. Senaryo kodu → 3. Sonuç / SQL** şeklindedir. İlk adımda her iki kullanımın gerçek entity sınıfları ve annotation'ları, ikinci adımda çalışan Java metotları renkli olarak yan yana açılır.
- Her adımda tek ana buton vardır: **Senaryo kodunu göster → Karşılaştırmayı çalıştır → Karşılaştırmayı tekrar çalıştır**. Çalıştırma iki kullanımı H2 üzerinde çalıştırır ve **Canlı sonucu gör** adımını otomatik açar.
- **Kodu karşılaştır** adımında servislerin altında çağrılan **repository metotları ve sorguları** da yan yana görünür: derived query, `@Query`, `@EntityGraph`, projection ve sayfalama tanımları gerçek kaynak dosyasından alınır. Spring Data'dan miras alınan metotlarda repository'nin `extends` tanımı ve açıklaması gösterilir. Doğrudan JPA/JDBC kullanan teknik örneklerde repository çağrısı olmadığı belirtilir.
- Projection ekranlarında **OrderView interface'i ve OrderSummary record DTO'su** da görünür. Repository JPQL/SQL sorguları çok satırlı Java text block'larıdır; canlı sonuç SQL'leri de girintili gösterilir. API'deki `sql` ölçülen ifadeleri, `formattedSql` sunum biçimini taşır.
- Inheritance ekranlarının **Tablo tasarımı** bölümü çalışan H2'den kolonları, PK/FK bağlantılarını ve örnek kayıtları okur: SINGLE_TABLE discriminator'ı, JOINED PK/FK bağlantısı ve TABLE_PER_CLASS'ta tekrarlanan inherited kolonlar görünür.
- Propagation ve exception örneklerinde **Annotation'lı servis metotları** ile çağrı senaryosu ayrı görünür. `rollbackFor` iki tarafta aynı checked exception ve aynı yazımla karşılaştırılır: varsayılan annotation **1 kayıt commit**, `rollbackFor` **0 kayıt**. JDBC NESTED de ayrı bean'lerde `@Transactional(transactionManager = "demoJdbcTransactionManager", propagation = NESTED)` ile gerçekten çalışır.
- Outer transaction'lar da **TransactionFlowService üzerindeki `@Transactional`** ile başlar; child çağrıları ayrı **TransactionSteps** bean'inin proxy'sinden geçer. Fetch, query, cache, entity örnekleri ve hazır veri yükleme de annotation ile çalışır. Annotation eksikliği, yalnızca bunu anlatan hatalı lazy/L1 örneklerinde görünür.
- Kodun sorunlu satırları **kırmızı ✕**, düzeltmeyi sağlayan satırlar **yeşil ✓** olarak işaretlenir. İki tarafın ortak kodu ve entity mapping'i **mavi •** görünür. Satırın üzerine gelince neden vurgulandığı açıklanır; kaynak dosyası görünümünde aynı işaretler korunur.
- Açık tema slayt paletini kullanır: açık gri `#eaedee`, siyah `#1a1a1a`, turuncu `#da6028` ve yeşil `#489788`. Kod ve sonuç panelleri de açık renktedir.
- Entity tasarımında **İlgili model** listesinden child, parent ve kalıtım sınıfları arasında geçebilirsin. Mapping aynı kaldığında, farkı sorgu veya transaction'ın oluşturduğu açıklanır.
- **Kaynak dosyaları** ile sunum kodlarını aç. **Sunum ayarları** menüsünde açıklamaları gizleyebilir ve kod yazı boyutunu değiştirebilirsin. Çalıştırınca açıklama/sonuç görünümü geri gelir. Satır numaraları gerçek kaynak dosyasına aittir.
- Doğrudan yalnızca renkli kod: <http://localhost:8080/?view=code&case=fetch-select>. Bir dosyayı açmak için `?view=code&source=DemoOrder.java` da kullanılabilir.
- **Ek gösterimler → Yalnızca seçili örneği çalıştır** tek case'in SQL ve dönen verisini açar.
- **Ek gösterimler → 5 fetch yöntemini karşılaştır** aynı 6 sipariş ve 18 kalem üzerinde SELECT sayılarını karşılaştırır.
- Swagger: <http://localhost:8080/swagger-ui.html>
- H2 Console: <http://localhost:8080/h2-console/> — JDBC URL: `jdbc:h2:mem:jpa-presentation`, kullanıcı `sa`, parola boş. Console'daki JDBC URL'yi mutlaka bununla değiştir.

IDE'de `TrainingApiApplication` sınıfını JDK 25 ile çalıştırmak yeterli; aktif profil belirtmezsen `demo` seçilir. PDF'nin slayt numarası her case'in yanında bulunur. Kodlar `src/main/java/com/trendyol/trainingapi/presentation/` altında; entity mapping'leri `model/` içinde. [Sunum rehberi ve tüm case'ler](docs/PRESENTATION.md).

## Tek dosyayla çalıştırma

```bash
./mvnw verify
java -jar target/training-api-0.0.1-SNAPSHOT.jar
```

Sunumdan önce build yap; jar dosyasının çalışması için Maven veya internet gerekmez. Bellekteki H2 verisi her açılışta sıfırlanır ve hazır veri eklenir. Cascade/lifecycle/batch örnekleri rollback edilir; commit gösteren transaction örnekleri kendi audit kayıtlarını temizler. Sequence değerlerinde boşluk olması normaldir.

## API üzerinden örnek

Lazy ve fetch örnekleri gerçek sipariş okuma akışını kullanır: **Controller → @Transactional servis → Repository → DTO**. `spring.jpa.open-in-view=false` ana konfigürasyonda ve demo profilinde açıkça ayarlıdır. Doğru servis entity yerine `OrderCard`/`OrderListResult` döndürür. Transaction, lazy erişimin servis içinde yapılmasını sağlar; N+1 için repository'de JOIN FETCH / EntityGraph / batch fetch planı ayrıca gerekir.

```bash
# Doğru: servis transaction'ı içinde lazy kalemler DTO'ya dönüşür.
curl http://localhost:8080/api/presentation/orders/1
# Doğru: repository fetch planı ile tek sorguda sipariş detayı.
curl http://localhost:8080/api/presentation/orders/1/with-items
# Hatalı: repository transaction'ı kapandıktan sonra DTO mapping → HTTP 500, LazyInitializationException.
curl http://localhost:8080/api/presentation/orders/1/without-transaction
```

Bu hatayı oluşturmak için `Hibernate.initialize`, `EntityManager.clear()` veya `detach()` çağrılmaz. İlk seviye cache de aynı müşteri servisinin iki repository okumasıyla; ikinci seviye cache ayrı `@Transactional` ürün servisi çağrılarıyla gösterilir. Lifecycle ve bulk insert konularında gereken düşük seviye JPA işlemleri ayrı öğretici örneklerdedir.

```bash
curl http://localhost:8080/api/demo/cases
curl -X POST http://localhost:8080/api/demo/cases/fetch-select
curl -X POST http://localhost:8080/api/demo/cases/fetch-join
curl http://localhost:8080/api/demo/lessons/fetch-select
curl -X POST http://localhost:8080/api/demo/cases/fetch-select/comparison
```

[demo.http](demo.http) dosyasını IntelliJ HTTP Client veya VS Code REST Client ile kullanabilirsin. Yanıtta `data`, `sql`, `sqlStatementCount`, `selectCount`, `jdbcBatchExecutions` ve `elapsedMs` bulunur. SQL ifadesi sayısı, batch işlemlerinde ağ round trip sayısı anlamına gelmez. JDBC batch sayacı Hibernate'in gerçek `executeBatch` olaylarını ölçer.

## Testler

```bash
./mvnw test
```

Tüm case'ler ve 44 hatalı/doğru karşılaştırma iki kez çalıştırılır. Fixture'ın korunduğu, beklenen hataların türü, N+1 çözümlerinin sorgu sayıları, gerçek batch/cache işlemleri, kaybolan yazımlar, commit/rollback sonuçları, entity annotation'ları ve HTTP/Swagger/kaynak/H2 uçları doğrulanır. Ekrandaki metot ve entity parçaları paketlenmiş gerçek Java kaynağından alınır.

Eski order/user/session API'leri korunur. Demo profilinde eski order API'si için örnek kullanıcı ve sipariş de eklenir; session kayıtları bellekte TTL ile tutulur. Mevcut `dev` ve `prod` profilleri önceki PostgreSQL/Redis bağlantı ayarlarını kullanmaya devam eder. Sunum örnekleri `demo` profiline bağlıdır.
