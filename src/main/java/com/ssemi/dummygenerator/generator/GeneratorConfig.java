package com.ssemi.dummygenerator.generator;

public class GeneratorConfig {

    private final int sampleCount;
    private final int orderCount;
    private final boolean reset;

    public GeneratorConfig(int sampleCount, int orderCount, boolean reset) {
        this.sampleCount = sampleCount;
        this.orderCount = orderCount;
        this.reset = reset;
    }

    public int getSampleCount() { return sampleCount; }
    public int getOrderCount() { return orderCount; }
    public boolean isReset() { return reset; }

    public static GeneratorConfig defaults() {
        return new GeneratorConfig(10, 50, false);
    }
}
