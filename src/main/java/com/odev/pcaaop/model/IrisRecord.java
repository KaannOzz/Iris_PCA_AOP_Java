package com.odev.pcaaop.model;

public class IrisRecord {
    private final double sepalLength;
    private final double sepalWidth;
    private final double petalLength;
    private final double petalWidth;
    private final String species;

    public IrisRecord(double sepalLength, double sepalWidth, double petalLength, double petalWidth, String species) {
        this.sepalLength = sepalLength;
        this.sepalWidth = sepalWidth;
        this.petalLength = petalLength;
        this.petalWidth = petalWidth;
        this.species = species;
    }

    public double[] toFeatureArray() {
        return new double[]{sepalLength, sepalWidth, petalLength, petalWidth};
    }

    public double getSepalLength() { return sepalLength; }
    public double getSepalWidth() { return sepalWidth; }
    public double getPetalLength() { return petalLength; }
    public double getPetalWidth() { return petalWidth; }
    public String getSpecies() { return species; }
}