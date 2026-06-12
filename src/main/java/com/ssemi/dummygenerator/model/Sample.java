package com.ssemi.dummygenerator.model;

public class Sample {
    private String sampleId;
    private String name;
    private double avgProdTime;
    private double yield;
    private int stock;

    public Sample() {}

    public Sample(String sampleId, String name, double avgProdTime, double yield, int stock) {
        this.sampleId = sampleId;
        this.name = name;
        this.avgProdTime = avgProdTime;
        this.yield = yield;
        this.stock = stock;
    }

    public String getSampleId() { return sampleId; }
    public void setSampleId(String sampleId) { this.sampleId = sampleId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getAvgProdTime() { return avgProdTime; }
    public void setAvgProdTime(double avgProdTime) { this.avgProdTime = avgProdTime; }

    public double getYield() { return yield; }
    public void setYield(double yield) { this.yield = yield; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}
