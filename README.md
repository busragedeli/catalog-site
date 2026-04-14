# Züccaciye Katalog Sitesi

Spring Boot + Thymeleaf ile hazırlanmış katalog projesi.

## En Kolay Kullanım

Bu proje artık varsayılan olarak veritabanısız çalışır.

- Ürünler `data/catalog-products.csv` dosyasında tutulur
- Bu dosyayı Excel ile açıp düzenleyebilirsin
- Uygulama açıldığında örnek ürünleri otomatik oluşturur
- Daha sonra istersen aynı projeyi MySQL moduna alabiliriz

Yani ilk aşamada MySQL kurmak zorunda değilsin.

## Çalışma Modları

### 1. CSV Modu

Varsayılan mod budur.

- Profil: `csv`
- Veri kaynağı: `data/catalog-products.csv`
- IntelliJ ile açıp direkt çalıştırmak için en kolay seçenek

### 2. MySQL Modu

İstersen sonradan veritabanına geçebilirsin.

- Profil: `mysql`
- SQL dosyaları: `database/00-create-database.sql`, `database/01-schema.sql`, `database/02-seed.sql`

## IntelliJ'de Hızlı Başlangıç

Hiç MySQL kurmadan çalıştırmak için:

1. Projeyi IntelliJ içinde aç
2. `CatalogApplication` sınıfını çalıştır
3. Uygulama `http://localhost:8080` adresinde açılır

Bu modda ürünler CSV dosyasına yazılır.

## Excel ile Kullanım

En rahat yol artık Excel şablonu ile çalışmak.

Akış:

1. `http://localhost:8080/admin/upload` sayfasına git
2. `Excel şablonu indir` bağlantısına tıkla
3. Dosyayı Excel'de doldur
4. Aynı sayfadan `.xlsx` dosyasını yükle

Sistem yüklenen Excel dosyasını içeri alır ve verileri yine şu CSV dosyasına kaydeder:

- `data/catalog-products.csv`

Senaryolar:

- Excel şablonunu indirip doğrudan doldurabilirsin
- Repo içindeki sabit örnek dosyayı kullanabilirsin: `src/main/resources/static/samples/products-template.xlsx`
- Mevcut ürünleri Excel olarak dışa aktarabilirsin
- Ürünleri admin ekranından CSV yükleyerek içeri alabilirsin
- CSV dosyasını Excel ile açıp ürünleri düzenleyebilirsin
- Excel dosyasını tekrar CSV olarak kaydedip sisteme yükleyebilirsin

Not: `IMAGES` alanında birden fazla görsel varsa aynı hücre içinde virgülle yazmalısın.

## Ürün Fotoğrafı Yükleme

Admin ekranında artık ayrı bir görsel yükleme bölümü var.

Akış:

1. `/admin/upload` sayfasına git
2. İstersen SKU gir
3. Fotoğrafları seçip yükle
4. Sistem sana hazır görsel yolları üretir
5. Bu değeri CSV dosyasındaki `IMAGES` alanına yapıştır

Yüklenen dosyalar:

- Yerelde: `data/uploads/products/...`
- Tarayıcı yolu: `/uploads/products/...`

## MySQL'e Geçmek İstersen

İki yol var.

### Yol 1: Docker ile

```bash
docker compose up --build
```

Bu kurulum şunları ayağa kaldırır:

- Uygulama: `http://localhost:8080`
- Adminer: `http://localhost:8081`
- MySQL: `localhost:3306`

Bu modda aktif profil `prod,mysql` olarak çalışır.

### Yol 2: Elle MySQL Kurup Bağlamak

1. MySQL kur
2. `catalog_db` veritabanını oluştur
3. `database/00-create-database.sql`
4. `database/01-schema.sql`
5. Gerekirse `database/02-seed.sql`
6. IntelliJ içinde aktif profili `mysql` yap

Örnek VM option:

```bash
-Dspring.profiles.active=mysql
```

## Önemli Dosyalar

- `src/main/resources/application.properties`: genel ayarlar
- `src/main/resources/application-csv.properties`: CSV modu
- `src/main/resources/application-mysql.properties`: MySQL modu
- `src/main/resources/application-prod.properties`: prod ayarları
- `src/main/java/com/example/catalog/service/CsvProductService.java`: veritabanısız ürün servisi
- `src/main/java/com/example/catalog/service/ExcelCatalogService.java`: Excel import/export servisi
- `src/main/java/com/example/catalog/service/JpaProductService.java`: MySQL ürün servisi
- `src/main/resources/static/samples/products-template.csv`: örnek CSV şablonu

## Google'da Açılması

İnternette link almak ile Google'da görünmek farklı şeylerdir.

Önce:

1. Siteyi yayına alırız
2. Domain bağlarız
3. `CATALOG_BASE_URL` değerini gerçek domain yaparız

Sonra:

1. Google Search Console'a siteyi ekleriz
2. `/sitemap.xml` adresini göndeririz

Projede şu SEO uçları hazır:

- `/robots.txt`
- `/sitemap.xml`

## Railway ile Yayınlama

Bu proje Railway için uygundur.

Önerilen kurulum:

1. Projeyi GitHub'a gönder
2. Railway'de yeni proje aç
3. GitHub repo'yu bağla
4. Servisi deploy et
5. Bir volume ekle ve mount path olarak `/app/data` ver
6. Şu env değerlerini ekle:

```bash
SPRING_PROFILES_ACTIVE=prod,csv
CATALOG_BASE_URL=https://alanadiniz.com
CATALOG_WHATSAPP_NUMBER=905000000000
CATALOG_SEED_DEMO_DATA=false
```

İstersen `.env.example` dosyasındaki örnek değerleri kullanabilirsin.

Not:

- CSV verileri `catalog-products.csv` içinde saklanır
- Yüklenen fotoğraflar `uploads/` altında saklanır
- Volume kullanmazsan bu dosyalar yeni deploylarda kaybolabilir

İlk test için Railway'in verdiği geçici linki de kullanabilirsin.

## Domain Satın Alma

En kolay yol iki şekilde olur:

1. Domain'i doğrudan Railway içinden almak
2. Domain'i Cloudflare Registrar gibi bir yerden alıp Railway'e bağlamak

Eğer en az uğraş istiyorsan önce Railway üstünden geçici link al, sonra domain satın alıp bağla.

## Bu Haliyle Deploy Adımları

En pratik sıra şudur:

1. IntelliJ'de son kez lokal test yap
2. Projeyi GitHub'a push et
3. Railway'de `Deploy from GitHub Repo` seç
4. Deploy bitince bir volume ekle
5. Mount path olarak `/app/data` yaz
6. Variables bölümünde `SPRING_PROFILES_ACTIVE=prod,csv` ekle
7. `CATALOG_BASE_URL` değerini önce Railway linki, sonra kendi domainin yap
8. `https://site-adresin/health` açılıyor mu kontrol et
9. `https://site-adresin/admin/upload` açılıyorsa Excel/CSV yükleme testi yap

## Sonuç

Benim önerim şu:

- Şimdilik CSV/Excel ile devam edelim
- Siteyi ayağa kaldıralım
- Ürün girişlerini oturtalım
- Sonra ihtiyaç olursa MySQL'e geçelim

Bu senin için en az teknik yük çıkaran yol.
