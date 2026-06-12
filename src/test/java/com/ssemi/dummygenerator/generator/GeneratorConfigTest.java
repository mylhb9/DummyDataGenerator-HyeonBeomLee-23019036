package com.ssemi.dummygenerator.generator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GeneratorConfig VO 테스트")
class GeneratorConfigTest {

    @Test
    @DisplayName("전체 생성자로 모든 필드가 초기화된다")
    void 전체_생성자로_모든_필드가_초기화된다() {
        GeneratorConfig config = new GeneratorConfig(5, 20, true);

        assertThat(config.getSampleCount()).isEqualTo(5);
        assertThat(config.getOrderCount()).isEqualTo(20);
        assertThat(config.isReset()).isTrue();
    }

    @Test
    @DisplayName("defaults()는 기본값(10, 50, false)을 반환한다")
    void defaults는_기본값을_반환한다() {
        GeneratorConfig config = GeneratorConfig.defaults();

        assertThat(config.getSampleCount()).isEqualTo(10);
        assertThat(config.getOrderCount()).isEqualTo(50);
        assertThat(config.isReset()).isFalse();
    }
}
