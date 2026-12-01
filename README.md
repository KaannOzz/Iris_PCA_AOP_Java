# Iris Veri Seti Üzerinde PCA Uygulaması ve Spring AOP Tabanlı İzleme Sistemi

Bu proje, makine öğrenmesinin klasik veri setlerinden biri olan **Iris** veri seti üzerinde **Temel Bileşenler Analizi (PCA)** ile boyut indirgeme işlemini gerçekleştirirken; tüm yürütme adımlarının **Java** ve **Spring AOP (Aspect-Oriented Programming)** yaklaşımıyla izlenmesini, doğrulanmasını, loglanmasını ve performans analizinin yapılmasını sağlar.

---

## Mimari Tasarım

Projede **Nesneye Yönelik Programlama (OOP)** ve **İlgi Alanlarının Ayrılması (Separation of Concerns)** ilkeleri uygulanmıştır. İş mantığı ile sistem izleme gereksinimleri birbirinden tamamen ayrılmıştır:

```text
iris-pca-aop-java/
├── pom.xml                                      # Maven bağımlılık ve derleme yapılandırması
├── iris.csv                                     # Iris veri seti (150 kayıt, 4 öznitelik)
├── iris_pca_dagilim.png                         # 2B PCA projeksiyon dağılım grafiği
├── iris_pca_varyans.png                         # Temel bileşenlerin açıklanan varyans grafiği
├── pca_aop_execution.log                        # Çalışma zamanı AOP log kayıtları
└── src/main/
    ├── resources/
    │   └── logback.xml                          # SLF4J & Logback konsol/dosya yapılandırması
    └── java/com/odev/pcaaop/
        ├── Main.java                            # Uygulama giriş noktası ve hata test senaryosu
        ├── config/
        │   └── AppConfig.java                   # Spring @Configuration ve @EnableAspectJAutoProxy
        ├── model/
        │   ├── IrisRecord.java                  # Iris veri örneği model sınıfı
        │   └── PcaResult.java                   # PCA dönüşüm çıktıları ve varyans oranları modeli
        ├── aspect/
        │   ├── MonitoringAspect.java            # @Aspect (@Before, @Around, @AfterReturning, @AfterThrowing)
        │   └── PerformanceMetricsCollector.java # Merkezi süre ve bellek metrikleri toplayıcı
        └── service/
            └── IrisPcaService.java              # Veri yükleme, analiz, standartlaştırma, PCA ve çizim
```

---

## Gerçekleştirilen İşlemler

### 1. Iris Veri Seti ve PCA Süreci (`IrisPcaService`)
* **Veri Yükleme ve Kapsam Analizi:** 3 farklı süsen türüne (*Setosa, Versicolor, Virginica* — her biri 50 örnek) ait toplam 150 kayıt ve 4 sayısal öznitelik (*Sepal Length, Sepal Width, Petal Length, Petal Width*) yüklenerek tanımlayıcı istatistikleri hesaplanır.
* **Veri Ön İşleme:** PCA'nın ölçek duyarlılığını gidermek amacıyla tüm özniteliklere Z-Skoru standartlaştırması ($\mu = 0, \sigma = 1$) uygulanır.
* **Temel Bileşenler Analizi (PCA):** `Apache Commons Math` kütüphanesinin `Covariance` ve `EigenDecomposition` sınıfları kullanılarak kovaryans matrisinin özdeğer ve özvektör ayrışımı yapılır. 4 boyutlu veri, toplam varyansın **%95,81**'ini koruyacak şekilde 2 temel bileşene (`PC1: %72,96`, `PC2: %22,85`) indirgenir.
* **Görselleştirme:** `XChart` kütüphanesi kullanılarak 2 boyutlu PCA kümeleme grafiği ve açıklanan varyans oranları grafiği PNG formatında dışa aktarılır.

### 2. AOP (Aspect-Oriented Programming) İzleme Katmanı (`MonitoringAspect`)
* **Zamanlama ve Bellek Ölçümü (`@Around`):** `System.nanoTime()` ile milisaniye hassasiyetinde çalışma süresi, JVM `Runtime` üzerinden bellek kullanımı ölçülür.
* **Veri Doğrulama (`@Before` & `@AfterReturning`):** Metot giriş ve çıkışlarında `null`, boş liste/matris, `NaN` ve `Infinite` kontrolleri otomatik gerçekleştirilir.
* **Log Yönetimi (`SLF4J` & `Logback`):** Tüm çağrı adımları tarih-saat damgasıyla birlikte hem konsola hem de `pca_aop_execution.log` dosyasına yazılır.
* **Hata Yönetimi (`@AfterThrowing`):** Çalışma sırasında fırlatılan istisnalar yakalanarak merkezi olarak loglanır. Uygulama içerisinde yapay `NaN` değeri enjekte edilerek hata yakalama mekanizması test edilir.
* **Performans Metrikleri Raporu (`PerformanceMetricsCollector`):** Yürütme sonunda tüm metotların çağrı sayısı, ortalama süresi, bellek farkı ve başarı durumları özet tablo halinde sunulur.

---

## Görsel Çıktılar

| 2B PCA Projeksiyon Dağılımı | Açıklanan Varyans Oranları |
| :---: | :---: |
| ![2B PCA Dağılım Grafiği](iris_pca_dagilim.png) | ![Açıklanan Varyans Grafiği](iris_pca_varyans.png) |

---

## Kullanılan Teknolojiler ve Kütüphaneler

| Teknoloji / Kütüphane | Sürüm | Kullanım Amacı |
| :--- | :--- | :--- |
| **Java / Maven** | JDK 21+ / 3.9+ | Çekirdek programlama dili ve bağımlılık yönetimi |
| **Spring Context & AOP** | 6.2.0 | IoC konteyneri ve proxy tabanlı AOP yönetimi |
| **AspectJ Weaver** | 1.9.22.1 | `@Aspect`, `@Pointcut` ve *Advice* anotasyon desteği |
| **Apache Commons Math** | 3.6.1 | Kovaryans matrisi, özdeğer ayrışımı ve istatistikler |
| **XChart** | 3.8.8 | Scatter ve Bar grafik üretimi |
| **SLF4J & Logback** | 2.0.16 / 1.5.12 | Yapılandırılmış konsol ve dosya loglama |

---

## Kurulum ve Çalıştırma

1. Depoyu bilgisayarınıza klonlayın:
   ```bash
   git clone [https://github.com/KULLANICI_ADIN/iris-pca-aop-java.git](https://github.com/KULLANICI_ADIN/iris-pca-aop-java.git)
   cd iris-pca-aop-java
   ```

2. Projeyi derleyin ve çalıştırın:
   ```bash
   mvn compile exec:java
   ```
