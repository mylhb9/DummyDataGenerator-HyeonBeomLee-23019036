package com.ssemi.dummygenerator.model.enums;

import java.util.Random;

public enum OrderStatus {
    RESERVED(10),
    CONFIRMED(25),
    PRODUCING(10),
    RELEASE(50),
    REJECTED(5);

    private final int weight;

    OrderStatus(int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public static OrderStatus weightedRandom(Random random) {
        int total = 0;
        for (OrderStatus status : values()) {
            total += status.weight;
        }
        int roll = random.nextInt(total);
        int cumulative = 0;
        OrderStatus[] statuses = values();
        for (int i = 0; i < statuses.length - 1; i++) {
            cumulative += statuses[i].weight;
            if (roll < cumulative) {
                return statuses[i];
            }
        }
        return statuses[statuses.length - 1];
    }
}
