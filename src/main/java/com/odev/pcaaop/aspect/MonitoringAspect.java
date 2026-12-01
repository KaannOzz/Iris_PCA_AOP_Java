package com.odev.pcaaop.aspect;

import com.odev.pcaaop.model.IrisRecord;
import com.odev.pcaaop.model.PcaResult;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Aspect
@Component
public class MonitoringAspect {

    private static final Logger logger = LoggerFactory.getLogger(MonitoringAspect.class);

    @Pointcut("execution(* com.odev.pcaaop.service.IrisPcaService.*(..))")
    public void serviceMethods() {
    }

    @Before("serviceMethods()")
    public void logAndValidateBefore(JoinPoint joinPoint) {
        String methodName = joinPoint.getSignature().getName();
        logger.info("[GİRİŞ] '{}' metodu çağrıldı.", methodName);

        Object[] args = joinPoint.getArgs();
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg == null) {
                throw new IllegalArgumentException("Doğrulama Hatası (" + methodName + "): Argüman " + i + " null olamaz.");
            }
            if (arg instanceof List<?> list) {
                if (list.isEmpty()) {
                    throw new IllegalArgumentException("Doğrulama Hatası (" + methodName + "): Veri listesi boş olamaz.");
                }
                for (Object item : list) {
                    if (item instanceof IrisRecord rec) {
                        for (double val : rec.toFeatureArray()) {
                            if (Double.isNaN(val) || Double.isInfinite(val)) {
                                throw new IllegalArgumentException("Doğrulama Hatası (" + methodName + "): Iris kaydında NaN veya Sonsuz (Inf) değer tespit edildi.");
                            }
                        }
                    }
                }
            } else if (arg instanceof double[][] matrix) {
                if (matrix.length == 0 || matrix[0].length == 0) {
                    throw new IllegalArgumentException("Doğrulama Hatası (" + methodName + "): Özellik matrisi boş olamaz.");
                }
                for (double[] row : matrix) {
                    for (double val : row) {
                        if (Double.isNaN(val) || Double.isInfinite(val)) {
                            throw new IllegalArgumentException("Doğrulama Hatası (" + methodName + "): Matriste NaN veya Sonsuz (Inf) değer mevcut.");
                        }
                    }
                }
            }
        }
        logger.info("[DOĞRULAMA] '{}' girdi kontrolleri başarıyla geçti.", methodName);
    }

    @Around("serviceMethods()")
    public Object measurePerformance(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        Runtime runtime = Runtime.getRuntime();
        long memBefore = runtime.totalMemory() - runtime.freeMemory();
        long startTime = System.nanoTime();
        String status = "BAŞARILI";

        try {
            return joinPoint.proceed();
        } catch (Throwable ex) {
            status = "HATA";
            throw ex;
        } finally {
            long elapsedNs = System.nanoTime() - startTime;
            long memAfter = runtime.totalMemory() - runtime.freeMemory();
            double durationMs = elapsedNs / 1_000_000.0;
            double memDeltaKb = Math.max(0.0, (memAfter - memBefore) / 1024.0);

            PerformanceMetricsCollector.record(methodName, durationMs, memDeltaKb, status);
            logger.info(String.format("[PERFORMANS] '%s' -> Süre: %.4f ms | Bellek Kullanımı: %.2f KB | Durum: %s",
                    methodName, durationMs, memDeltaKb, status));
        }
    }

    @AfterReturning(pointcut = "serviceMethods()", returning = "result")
    public void logAndValidateAfter(JoinPoint joinPoint, Object result) {
        String methodName = joinPoint.getSignature().getName();
        if (result instanceof PcaResult pcaResult) {
            for (double[] row : pcaResult.getProjectedData()) {
                for (double val : row) {
                    if (Double.isNaN(val)) {
                        throw new IllegalStateException("Çıktı Doğrulama Hatası (" + methodName + "): PCA çıktısında NaN oluştu.");
                    }
                }
            }
        }
        logger.info("[ÇIKIŞ] '{}' metodu başarıyla tamamlandı.", methodName);
    }

    @AfterThrowing(pointcut = "serviceMethods()", throwing = "ex")
    public void handleException(JoinPoint joinPoint, Throwable ex) {
        String methodName = joinPoint.getSignature().getName();
        logger.error("[HATA YÖNETİMİ] '{}' metodunda istisna yakalandı -> Tür: {} | Mesaj: {}",
                methodName, ex.getClass().getSimpleName(), ex.getMessage());
    }
}