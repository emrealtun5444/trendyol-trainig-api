# Spring Data JPA & Transaction Management — Canlı Sunum

`spring-data-jpa-v2.pdf` sunumundaki konuları kod ve çalışan uygulama üzerinden anlatmak için hazırlanmış demo projesi. **44 senaryonun her birinde hatalı kullanım, doğru kullanım ve çalıştırılabilir karşılaştırma** bulunur.

Proje **Java 25**, **Spring Boot 4.2.0**, **Spring Framework 7.1** ve **Hibernate 7.4** kullanır. Sunum için **H2** bellek veritabanı yeterlidir; PostgreSQL, Redis veya Docker kurulumu gerekmez. Hibernate ikinci seviye cache örnekleri JCache ve Caffeine ile çalışır.

## Çalıştırma

### Terminalden hızlı başlangıç

Proje kök dizininde aşağıdaki komutları çalıştır:

```bash
java -version
./mvnw -version
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Java ve Maven çıktılarında **JDK 25** seçili olmalıdır. Proje Maven Wrapper içerir; ayrıca Maven kurmak gerekmez. İlk çalıştırmada Maven ve bağımlılıkların indirilmesi için internet bağlantısı gerekir.

Komut sunum için `demo` profilini açıkça seçer. Aktif profil belirtilmediğinde de varsayılan profil `demo` olur. Uygulama açıldıktan sonra **<http://localhost:8080/>** adresine git. Terminalde `Ctrl+C` ile durdurabilirsin.

### IDE üzerinden çalıştırma

1. Projeyi Maven projesi olarak içe aktar.
2. Project SDK ve Maven JVM / Runner JRE ayarlarında **JDK 25** seç.
3. Ekranda gösterilen Java kaynaklarının classpath'e kopyalanması için proje kökünde `./mvnw compile` çalıştır.
4. [TrainingApiApplication.java](src/main/java/com/trendyol/trainingapi/TrainingApiApplication.java) sınıfını çalıştır. Program arguments alanına `--spring.profiles.active=demo` yazabilirsin.
5. **<http://localhost:8080/>** adresini aç.

### Sunum için JAR hazırlama

Sunumdan önce testleri çalıştırıp uygulamayı paketle:

```bash
./mvnw verify
```

Ardından JAR dosyasını çalıştır:

```bash
java -jar target/training-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

Paketlenmiş uygulama için **Java 25** yeterlidir; çalıştırma sırasında Maven veya internet bağlantısı gerekmez. Demo ekranı, kod renklendirme dosyaları ve gösterilen Java kaynakları JAR içinde bulunur.

### Uygulama adresleri

| Ekran | Adres |
| --- | --- |
| Canlı sunum | <http://localhost:8080/> |
| Swagger / API dokümanı | <http://localhost:8080/swagger-ui.html> |
| H2 Console | <http://localhost:8080/h2-console/> |

H2 Console bağlantı bilgileri:

| Alan | Değer |
| --- | --- |
| Driver Class | `org.h2.Driver` |
| JDBC URL | `jdbc:h2:mem:jpa-presentation;MODE=PostgreSQL;DB_CLOSE_DELAY=-1` |
| User Name | `sa` |
| Password | Boş bırak |

H2, PostgreSQL uyumluluk modunda çalışır. Console'a uygulama çalışırken bağlanabilirsin.

## Sunum içeriği

Her senaryonun yanında PDF'deki slayt numarası görünür. Aşağıdaki bağlantılar uygulama çalışırken ilgili örneği açar.

| Konu | Slayt | Senaryo sayısı | Örnek |
| --- | --- | ---: | --- |
| LAZY / EAGER, N+1, SELECT, BatchSize, SUBSELECT, JOIN, JOIN FETCH, EntityGraph | 3–10 | 8 | [Sipariş listesi / N+1](http://localhost:8080/?case=fetch-select) |
| Interface ve class / record projection | 11 | 2 | [Interface Projection](http://localhost:8080/?case=projection-interface) |
| Page, Slice ve collection fetch ile pagination | 12 | 3 | [Page + COUNT](http://localhost:8080/?case=pagination-page) |
| Specification birleştirme ve native SQL parametre bağlama | 13 | 2 | [Specifications](http://localhost:8080/?case=specification) |
| Cascade PERSIST / MERGE / REMOVE / ALL ve orphanRemoval | 14 | 5 | [Cascade PERSIST](http://localhost:8080/?case=cascade-persist) |
| OneToOne, ManyToOne, OneToMany, ManyToMany ve owning side | 15 | 1 | [JPA Relationships](http://localhost:8080/?case=relationships) |
| MappedSuperclass, SINGLE_TABLE, JOINED ve TABLE_PER_CLASS | 16–19 | 4 | [JOINED tablo tasarımı](http://localhost:8080/?case=inheritance-joined) |
| Entity lifecycle, managed / detached state ve dirty checking | 20–24 | 1 | [Entity Lifecycle](http://localhost:8080/?case=entity-lifecycle) |
| SEQUENCE / IDENTITY ve JDBC batch insert | 25 | 2 | [SEQUENCE + Batch Insert](http://localhost:8080/?case=batch-sequence) |
| Birinci ve ikinci seviye cache | 26–27 | 2 | [First Level Cache](http://localhost:8080/?case=cache-first-level) |
| Composite index ve EXPLAIN | 28 | 1 | [Index Strategy](http://localhost:8080/?case=index-strategy) |
| Open-in-view kapalıyken lazy erişim ve DTO dönüşümü | 29 | 1 | [open-in-view=false](http://localhost:8080/?case=open-in-view) |
| REQUIRED, REQUIRES_NEW, SUPPORTS, NOT_SUPPORTED, MANDATORY, NEVER, NESTED; readOnly, timeout ve checked exception / rollbackFor | 30–34 | 12 | [Propagation REQUIRED](http://localhost:8080/?case=tx-required) |
| **Toplam** | | **44** | |

Tüm senaryo kimlikleri, slayt eşleştirmeleri ve anlatıcı notları [Sunum rehberi](docs/PRESENTATION.md) içinde bulunur.

## Ekrandan senaryo gösterme

Soldaki **Senaryolar** listesinden konu seç. Arama alanıyla konu, slayt veya kaynak dosyası bulabilir; **Önceki / Sonraki** butonlarıyla ilerleyebilirsin.

1. **Entity'yi incele:** Gerçek entity sınıflarını ve mapping annotation'larını göster. **İlgili model** listesinden parent / child sınıflarını seç. Inheritance örneklerinde **Tablo tasarımı** bölümünde H2'nin oluşturduğu kolonlar, PK/FK bağlantıları ve örnek kayıtlar görünür.
2. **Kodu karşılaştır:** **Senaryo kodunu göster** butonuyla servis ve repository kodlarına geç. Projection örneklerinde DTO record ve interface tanımları; transaction örneklerinde outer / child servislerin gerçek `@Transactional` annotation'ları da aynı sayfada gösterilir.
3. **Canlı sonucu gör:** **Karşılaştırmayı çalıştır** butonuna bas. Hatalı ve doğru kullanım H2 üzerinde çalıştırılır; sonuç ekranı otomatik açılır. Dönen veri, beklenen exception, **formatlanmış SQL**, SELECT sayısı ve JDBC batch sayısını karşılaştır. **Karşılaştırmayı tekrar çalıştır** ile örneği yeniden gösterebilirsin.

Kod işaretleri:

- **Kırmızı ✕:** Bu senaryodaki sorunlu satır veya kullanım.
- **Yeşil ✓:** Düzeltmeyi sağlayan satır veya kullanım.
- **Mavi •:** İki tarafta ortak kullanılan kod veya entity mapping'i.

Vurgulanan satırın üzerine gelince açıklaması görünür. **Dosyayı aç** butonu gerçek kaynak dosyasına gider; satır numaraları ve işaretler dosya görünümünde de korunur. Açık tema sunumun renk paletini kullanır.

**Sunum ayarları** menüsünden açıklamaları gizleyip yalnızca kodlara odaklanabilir ve kod yazı boyutunu değiştirebilirsin. Bir senaryoyu doğrudan kod görünümünde açmak için [N+1 kod ekranı](http://localhost:8080/?view=code&case=fetch-select) veya [rollbackFor kod ekranı](http://localhost:8080/?view=code&case=tx-rollback-for) bağlantısını kullan.

**Ek gösterimler** menüsündeki **Yalnızca seçili örneği çalıştır**, tek örneğin SQL ve verisini gösterir. **5 fetch yöntemini karşılaştır** ise aynı hazır veri üzerinde yükleme stratejilerinin SELECT sayılarını birlikte gösterir.

## Sunumda gösterilecek sonuçlar

### Fetch stratejileri ve N+1

Hazır veride **6 sipariş, her siparişte 3 kalem, toplam 18 kalem ve 6 müşteri** vardır. **5 fetch yöntemini karşılaştır** çalıştırıldığında:

| Strateji | Senaryo kimliği | SELECT sayısı |
| --- | --- | ---: |
| SELECT / N+1 | `fetch-select` | 7 |
| BatchSize(3) | `fetch-batch` | 3 |
| SUBSELECT | `fetch-subselect` | 2 |
| JOIN FETCH | `fetch-join` | 1 |
| EntityGraph | `entity-graph` | 1 |

Sipariş okuma akışı **Controller → `@Transactional(readOnly = true)` servis → Repository → DTO** şeklindedir. Transaction içinde DTO mapping yapmak lazy erişimi mümkün kılar; N+1'i azaltmak için repository fetch planı da gerekir.

### Transaction ve exception örnekleri

- **REQUIRED / REQUIRES_NEW:** Outer servis transaction'ı annotation ile açar; child servis ayrı Spring bean'i üzerinden çağrılır. Outer işlem başarısız olduğunda REQUIRED yazımı rollback olur, REQUIRES_NEW yazımı bağımsız commit olarak kalır.
- **Checked exception / rollbackFor:** İki servis aynı audit yazımını yapar ve aynı checked exception'ı fırlatır. Varsayılan `@Transactional` ile **1 kayıt commit** olur; `@Transactional(rollbackFor = DemoCheckedException.class)` ile **0 kayıt** kalır. Exception sınıfı da ekranda gösterilir.
- **NESTED:** JPA manager'ın desteklemediği kullanım ve JDBC savepoint örneği karşılaştırılır. JDBC outer servisi REQUIRED transaction açar; child servis `@Transactional(transactionManager = "demoJdbcTransactionManager", propagation = Propagation.NESTED)` kullanır. Bu örnekte inner yazım rollback olur, outer kayıt commit edilir.
- **open-in-view=false:** Ana ve demo konfigürasyonlarında OSIV kapalıdır. Transaction'sız sipariş detayı servisinde DTO mapping gerçek `LazyInitializationException` üretir; doğru servis DTO'yu transaction içinde tamamlar.

Normal transaction sınırları annotation ile yönetilir. Hatalı lazy ve ilk seviye cache örnekleri, servis annotation'ının eksikliğinin etkisini gösterir.

### Hazır verinin tekrar kullanılması

H2 bellekte çalışır; uygulama her başladığında şema ve örnek veriler yeniden oluşturulur. Cache için bir ürün, inheritance için örnek ödeme kayıtları da yüklenir.

Veri değiştiren cascade, lifecycle ve batch gösterimleri çalıştırma sonrasında geri alınır. Commit gösteren transaction senaryoları audit kayıtlarını ölçümün ardından temizler. Böylece aynı örnek sunum sırasında tekrar çalıştırılabilir. Sequence değerlerinde boşluklar oluşabilir.

## API üzerinden çalıştırma

[demo.http](demo.http), IntelliJ HTTP Client veya VS Code REST Client ile tüm örnekleri çalıştırmak için hazır istekler içerir.

| İşlem | İstek |
| --- | --- |
| Senaryoları listele | `GET /api/demo/cases` |
| Senaryonun kodunu ve açıklamasını getir | `GET /api/demo/lessons/{id}` |
| Hatalı / doğru karşılaştırmayı çalıştır | `POST /api/demo/cases/{id}/comparison` |
| Tek örneği çalıştır | `POST /api/demo/cases/{id}` |
| Java kaynaklarını listele | `GET /api/demo/sources` |
| Kaynak dosyasını getir | `GET /api/demo/sources/{name}` |

Örneğin N+1 karşılaştırmasını çalıştırmak için:

```bash
curl -X POST http://localhost:8080/api/demo/cases/fetch-select/comparison
```

Karşılaştırma yanıtı `lesson`, `bad` ve `good` alanlarından oluşur. Her kullanımın `result` alanında `data`, `sql`, `formattedSql`, `sqlStatementCount`, `selectCount`, `jdbcBatchExecutions` ve `elapsedMs` bulunur. Tek örnek endpoint'i bu sonuç yapısını doğrudan döndürür.

`sql` ölçülen ifadeleri, `formattedSql` ekranda gösterilen girintili biçimi taşır. JDBC batch sayacı gerçek `executeBatch` olaylarını ölçer; SQL ifadesi sayısı ağ round trip sayısıyla aynı ölçüm değildir.

Gerçek sipariş API'si de sunumda kullanılabilir:

| Kullanım | İstek | Sonuç |
| --- | --- | --- |
| Transaction içinde lazy kalemleri DTO'ya dönüştür | `GET /api/presentation/orders/1` | HTTP 200 |
| JOIN FETCH ile sipariş detayını getir | `GET /api/presentation/orders/1/with-items` | HTTP 200 |
| Transaction kapandıktan sonra lazy kalemlere eriş | `GET /api/presentation/orders/1/without-transaction` | HTTP 500, `LazyInitializationException` |

## Testler

```bash
./mvnw test
```

Testler 44 senaryoyu ve hatalı / doğru karşılaştırmalarını tekrar çalıştırır. Hazır verinin korunması, beklenen exception türleri, sorgu sayıları, batch / cache davranışı, commit / rollback sonuçları, gerçek tablo şemaları ve ekranda gösterilen kaynak parçaları doğrulanır. `./mvnw verify` testleri çalıştırır ve JAR dosyasını da üretir.

## Kodun yerleşimi

| Konum | İçerik |
| --- | --- |
| [presentation](src/main/java/com/trendyol/trainingapi/presentation) | Senaryolar, servisler, repository'ler, DTO'lar ve demo API'si |
| [presentation/model](src/main/java/com/trendyol/trainingapi/presentation/model) | Entity tasarımları ve inheritance mapping'leri |
| [TransactionFlowService.java](src/main/java/com/trendyol/trainingapi/presentation/TransactionFlowService.java) | Annotation ile başlayan outer servis transaction'ları |
| [TransactionSteps.java](src/main/java/com/trendyol/trainingapi/presentation/TransactionSteps.java) | Child propagation, readOnly, timeout ve rollbackFor örnekleri |
| [static/demo](src/main/resources/static/demo) | Sunum ekranı, açık tema ve kod renklendirme |
| [DemoIntegrationTest.java](src/test/java/com/trendyol/trainingapi/presentation/DemoIntegrationTest.java) | Senaryoların ve demo API'sinin doğrulaması |
| [Sunum rehberi](docs/PRESENTATION.md) | Tüm senaryo kimlikleri, slayt eşleştirmeleri ve anlatıcı notları |

Sunum senaryoları `demo` profiline bağlıdır. Eski order / user / session API'leri de projede bulunur; `dev` ve `prod` profilleri mevcut PostgreSQL / Redis ayarlarını kullanır. Sunum için yukarıdaki `demo` çalıştırma komutlarını kullan.
