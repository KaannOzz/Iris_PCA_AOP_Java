package com.odev.pcaaop.service;

import com.odev.pcaaop.model.IrisRecord;
import com.odev.pcaaop.model.PcaResult;
import org.apache.commons.math3.linear.EigenDecomposition;
import org.apache.commons.math3.linear.MatrixUtils;
import org.apache.commons.math3.linear.RealMatrix;
import org.apache.commons.math3.stat.correlation.Covariance;
import org.apache.commons.math3.stat.descriptive.DescriptiveStatistics;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.XYSeries;
import org.knowm.xchart.style.Styler;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class IrisPcaService {

    private static final String IRIS_DATASET_URL =
            "https://raw.githubusercontent.com/mwaskom/seaborn-data/master/iris.csv";
    private static final String LOCAL_CSV_PATH = "iris.csv";

    public List<IrisRecord> loadDataset() throws Exception {
        Path path = Paths.get(LOCAL_CSV_PATH);
        List<String> lines;

        if (Files.exists(path)) {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } else {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(URI.create(IRIS_DATASET_URL).toURL().openStream(), StandardCharsets.UTF_8))) {
                lines = reader.lines().collect(Collectors.toList());
                Files.write(path, lines, StandardCharsets.UTF_8);
            }
        }

        List<IrisRecord> records = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split(",");
            records.add(new IrisRecord(
                    Double.parseDouble(parts[0]),
                    Double.parseDouble(parts[1]),
                    Double.parseDouble(parts[2]),
                    Double.parseDouble(parts[3]),
                    parts[4].trim()
            ));
        }
        return records;
    }

    public void exploreDataset(List<IrisRecord> records) {
        String[] featureNames = {"Sepal Length", "Sepal Width", "Petal Length", "Petal Width"};
        Map<String, Long> classCounts = records.stream()
                .collect(Collectors.groupingBy(IrisRecord::getSpecies, LinkedHashMap::new, Collectors.counting()));

        System.out.println("\n--- İRİS VERİ SETİ KAPSAM VE ÖZET BİLGİLERİ ---");
        System.out.println("Toplam Örnek Sayısı : " + records.size());
        System.out.println("Öznitelik Sayısı    : " + featureNames.length + " (" + String.join(", ", featureNames) + ")");
        System.out.println("Sınıf Dağılımı      : " + classCounts);
        System.out.println("\nTemel İstatistiksel Özet (Ortalama ± Std. Sapma):");

        for (int col = 0; col < 4; col++) {
            DescriptiveStatistics stats = new DescriptiveStatistics();
            for (IrisRecord r : records) {
                stats.addValue(r.toFeatureArray()[col]);
            }
            System.out.printf("  %-14s -> Ort: %.3f cm | Std: %.3f | Min: %.2f | Maks: %.2f%n",
                    featureNames[col], stats.getMean(), stats.getStandardDeviation(), stats.getMin(), stats.getMax());
        }
        System.out.println("-----------------------------------------------\n");
    }

    public double[][] preprocessData(List<IrisRecord> records) {
        int n = records.size();
        int d = 4;
        double[][] raw = new double[n][d];
        for (int i = 0; i < n; i++) {
            raw[i] = records.get(i).toFeatureArray();
        }

        double[][] standardized = new double[n][d];
        for (int col = 0; col < d; col++) {
            double sum = 0.0;
            for (int row = 0; row < n; row++) sum += raw[row][col];
            double mean = sum / n;

            double sqSum = 0.0;
            for (int row = 0; row < n; row++) sqSum += Math.pow(raw[row][col] - mean, 2);
            double std = Math.sqrt(sqSum / (n - 1));

            for (int row = 0; row < n; row++) {
                standardized[row][col] = (raw[row][col] - mean) / std;
            }
        }
        return standardized;
    }

    public PcaResult applyPca(double[][] standardizedData, List<IrisRecord> records, int numComponents) {
        RealMatrix dataMatrix = MatrixUtils.createRealMatrix(standardizedData);
        Covariance covariance = new Covariance(dataMatrix);
        RealMatrix covMatrix = covariance.getCovarianceMatrix();

        EigenDecomposition eigen = new EigenDecomposition(covMatrix);
        double[] eigenValues = eigen.getRealEigenvalues();

        Integer[] indices = {0, 1, 2, 3};
        Arrays.sort(indices, (a, b) -> Double.compare(eigenValues[b], eigenValues[a]));

        double totalVariance = Arrays.stream(eigenValues).sum();
        double[] varianceRatios = new double[eigenValues.length];
        RealMatrix projectionMatrix = MatrixUtils.createRealMatrix(4, numComponents);

        for (int i = 0; i < eigenValues.length; i++) {
            int sortedIdx = indices[i];
            varianceRatios[i] = (eigenValues[sortedIdx] / totalVariance) * 100.0;
            if (i < numComponents) {
                projectionMatrix.setColumnVector(i, eigen.getEigenvector(sortedIdx));
            }
        }

        RealMatrix projectedMatrix = dataMatrix.multiply(projectionMatrix);
        List<String> labels = records.stream().map(IrisRecord::getSpecies).collect(Collectors.toList());

        System.out.println("\n--- PCA ANALİZ SONUÇLARI ---");
        for (int i = 0; i < numComponents; i++) {
            System.out.printf("PC%d Açıklanan Varyans Oranı : %%%.2f%n", i + 1, varianceRatios[i]);
        }
        double keptVariance = Arrays.stream(varianceRatios).limit(numComponents).sum();
        System.out.printf("Toplam Korunan Varyans       : %%%.2f%n", keptVariance);
        System.out.println("-----------------------------\n");

        return new PcaResult(projectedMatrix.getData(), varianceRatios, labels);
    }

    public List<String> visualizeResults(PcaResult pcaResult) throws Exception {
        double[][] coords = pcaResult.getProjectedData();
        double[] ratios = pcaResult.getExplainedVarianceRatios();
        List<String> labels = pcaResult.getSpeciesLabels();

        XYChart scatterChart = new XYChartBuilder()
                .width(750).height(550)
                .title("Iris Veri Seti - 2B PCA Projeksiyonu")
                .xAxisTitle(String.format("1. Temel Bileşen (PC1 - %%%.2f)", ratios[0]))
                .yAxisTitle(String.format("2. Temel Bileşen (PC2 - %%%.2f)", ratios[1]))
                .build();

        scatterChart.getStyler().setDefaultSeriesRenderStyle(XYSeries.XYSeriesRenderStyle.Scatter);
        scatterChart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNE);
        scatterChart.getStyler().setMarkerSize(8);

        String[] speciesList = {"setosa", "versicolor", "virginica"};
        Color[] colors = {new Color(31, 119, 180), new Color(255, 127, 14), new Color(44, 160, 44)};

        for (int s = 0; s < speciesList.length; s++) {
            String sp = speciesList[s];
            List<Double> xVals = new ArrayList<>();
            List<Double> yVals = new ArrayList<>();
            for (int i = 0; i < labels.size(); i++) {
                if (labels.get(i).equalsIgnoreCase(sp)) {
                    xVals.add(coords[i][0]);
                    yVals.add(coords[i][1]);
                }
            }
            XYSeries series = scatterChart.addSeries(sp.toUpperCase(), xVals, yVals);
            series.setMarkerColor(colors[s]);
        }

        CategoryChart barChart = new CategoryChartBuilder()
                .width(650).height(500)
                .title("Temel Bileşenlerin Açıklanan Varyans Oranları")
                .xAxisTitle("Temel Bileşenler")
                .yAxisTitle("Açıklanan Varyans (%)")
                .build();

        barChart.getStyler().setLegendVisible(false);
        barChart.getStyler().setLabelsVisible(true);
        barChart.addSeries("Varyans (%)",
                Arrays.asList("PC1", "PC2", "PC3", "PC4"),
                Arrays.asList(ratios[0], ratios[1], ratios[2], ratios[3]));

        BitmapEncoder.saveBitmap(scatterChart, "iris_pca_dagilim", BitmapEncoder.BitmapFormat.PNG);
        BitmapEncoder.saveBitmap(barChart, "iris_pca_varyans", BitmapEncoder.BitmapFormat.PNG);

        return Arrays.asList("iris_pca_dagilim.png", "iris_pca_varyans.png");
    }
}