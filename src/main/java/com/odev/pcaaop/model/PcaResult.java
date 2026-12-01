package com.odev.pcaaop.model;

import java.util.List;

public class PcaResult {
    private final double[][] projectedData;
    private final double[] explainedVarianceRatios;
    private final List<String> speciesLabels;

    public PcaResult(double[][] projectedData, double[] explainedVarianceRatios, List<String> speciesLabels) {
        this.projectedData = projectedData;
        this.explainedVarianceRatios = explainedVarianceRatios;
        this.speciesLabels = speciesLabels;
    }

    public double[][] getProjectedData() { return projectedData; }
    public double[] getExplainedVarianceRatios() { return explainedVarianceRatios; }
    public List<String> getSpeciesLabels() { return speciesLabels; }
}