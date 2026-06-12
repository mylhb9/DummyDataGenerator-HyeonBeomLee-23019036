package com.ssemi.dummygenerator.service;

import java.time.LocalDateTime;

public class GenerationResult {

    private final int savedSampleCount;
    private final int savedOrderCount;
    private final boolean resetPerformed;
    private final LocalDateTime executedAt;

    public GenerationResult(int savedSampleCount, int savedOrderCount,
                            boolean resetPerformed, LocalDateTime executedAt) {
        this.savedSampleCount = savedSampleCount;
        this.savedOrderCount = savedOrderCount;
        this.resetPerformed = resetPerformed;
        this.executedAt = executedAt;
    }

    public int getSavedSampleCount() { return savedSampleCount; }
    public int getSavedOrderCount() { return savedOrderCount; }
    public boolean isResetPerformed() { return resetPerformed; }
    public LocalDateTime getExecutedAt() { return executedAt; }
}
