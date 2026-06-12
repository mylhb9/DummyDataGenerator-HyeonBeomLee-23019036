package com.ssemi.dummygenerator.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GenerationResult VO 테스트")
class GenerationResultTest {

    @Test
    @DisplayName("전체 생성자로 모든 필드가 초기화된다")
    void 전체_생성자로_모든_필드가_초기화된다() {
        LocalDateTime now = LocalDateTime.now();
        GenerationResult result = new GenerationResult(5, 20, true, now);

        assertThat(result.getSavedSampleCount()).isEqualTo(5);
        assertThat(result.getSavedOrderCount()).isEqualTo(20);
        assertThat(result.isResetPerformed()).isTrue();
        assertThat(result.getExecutedAt()).isEqualTo(now);
    }

    @Test
    @DisplayName("reset이 수행되지 않은 결과를 생성한다")
    void reset이_수행되지_않은_결과를_생성한다() {
        GenerationResult result = new GenerationResult(10, 50, false, LocalDateTime.now());

        assertThat(result.getSavedSampleCount()).isEqualTo(10);
        assertThat(result.getSavedOrderCount()).isEqualTo(50);
        assertThat(result.isResetPerformed()).isFalse();
    }
}
