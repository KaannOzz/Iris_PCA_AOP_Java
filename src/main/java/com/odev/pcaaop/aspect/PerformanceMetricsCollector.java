package com.odev.pcaaop.aspect;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PerformanceMetricsCollector {

    private static class MetricEntry {
        final double durationMs;
        final double memoryDeltaKb;
        final String status;

        MetricEntry(double durationMs, double memoryDeltaKb, String status) {
            this.durationMs = durationMs;
            this.memoryDeltaKb = memoryDeltaKb;
            this.status = status;
        }
    }

    private static final Map<String, List<MetricEntry>> METRICS = new LinkedHashMap<>();

    public static synchronized void record(String methodName, double durationMs, double memoryDeltaKb, String status) {
        METRICS.computeIfAbsent(methodName, k -> new ArrayList<>())
                .add(new MetricEntry(durationMs, memoryDeltaKb, status));
    }

    public static synchronized String generateReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n================================================================================\n");
        sb.append(String.format("%-24s | %-6s | %-15s | %-18s | %s%n",
                "METOT ADI", "ÇAĞRI", "ORT. SÜRE (ms)", "BELLEK FARKI (KB)", "DURUM"));
        sb.append("--------------------------------------------------------------------------------\n");

        for (Map.Entry<String, List<MetricEntry>> entry : METRICS.entrySet()) {
            String method = entry.getKey();
            List<MetricEntry> list = entry.getValue();
            int count = list.size();
            double avgDuration = list.stream().mapToDouble(e -> e.durationMs).average().orElse(0.0);
            double maxMem = list.stream().mapToDouble(e -> e.memoryDeltaKb).max().orElse(0.0);
            String statuses = list.stream().map(e -> e.status).distinct().collect(Collectors.joining(", "));

            sb.append(String.format("%-24s | %-6d | %-15.4f | %-18.2f | %s%n",
                    method, count, avgDuration, maxMem, statuses));
        }
        sb.append("================================================================================\n");
        return sb.toString();
    }
}