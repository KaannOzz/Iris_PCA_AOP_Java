package com.odev.pcaaop;

import com.odev.pcaaop.aspect.PerformanceMetricsCollector;
import com.odev.pcaaop.config.AppConfig;
import com.odev.pcaaop.model.IrisRecord;
import com.odev.pcaaop.model.PcaResult;
import com.odev.pcaaop.service.IrisPcaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;

public class Main {

    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        logger.info("=== JAVA İRİS PCA & SPRING AOP İZLEME SÜRECİ BAŞLATILDI ===");

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            IrisPcaService pcaService = context.getBean(IrisPcaService.class);

            // 1. Veri Setinin Yüklenmesi
            List<IrisRecord> dataset = pcaService.loadDataset();

            // 2. Veri Seti Kapsamının İncelenmesi
            pcaService.exploreDataset(dataset);

            // 3. Ön İşleme (Z-Skoru Standartlaştırma)
            double[][] standardizedData = pcaService.preprocessData(dataset);

            // 4. PCA Analizi (4 boyuttan 2 boyuta indirgeme)
            PcaResult pcaResult = pcaService.applyPca(standardizedData, dataset, 2);

            // 5. Sonuçların Görselleştirilmesi
            List<String> chartPaths = pcaService.visualizeResults(pcaResult);
            logger.info("PCA görselleştirme dosyaları oluşturuldu: {}", chartPaths);

            // 6. AOP Veri Doğrulama ve Hata Yönetimi Testi (Bilinçli NaN Hatası Enjeksiyonu)
            logger.info("--- AOP Hata Yakalama Mekanizması Test Ediliyor ---");
            try {
                List<IrisRecord> corruptedList = new ArrayList<>(dataset);
                corruptedList.set(0, new IrisRecord(Double.NaN, 3.5, 1.4, 0.2, "setosa"));
                pcaService.preprocessData(corruptedList);
            } catch (IllegalArgumentException e) {
                logger.info("Bozuk veri AOP katmanı (@Before & @AfterThrowing) tarafından yakalandı; uygulama güvenli biçimde devam ediyor.");
            }

            // 7. Toplanan Performans Metriklerinin Tablo Halinde Raporlanması
            System.out.println(PerformanceMetricsCollector.generateReport());

        } catch (Exception e) {
            logger.error("Uygulama çalıştırılırken beklenmeyen bir hata oluştu: ", e);
        }

        logger.info("=== SÜREÇ TAMAMLANDI ===");
    }
}