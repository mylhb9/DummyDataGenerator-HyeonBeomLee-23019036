package com.ssemi.dummygenerator.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Sample 도메인 객체 테스트")
class SampleTest {

    @Test
    @DisplayName("기본 생성자로 Sample을 생성할 수 있다")
    void 기본_생성자로_생성된다() {
        Sample sample = new Sample();
        assertThat(sample).isNotNull();
    }

    @Test
    @DisplayName("전체 생성자로 모든 필드가 초기화된다")
    void 전체_생성자로_모든_필드가_초기화된다() {
        Sample sample = new Sample("S-001", "실리콘 웨이퍼-8인치", 0.5, 0.92, 350);

        assertThat(sample.getSampleId()).isEqualTo("S-001");
        assertThat(sample.getName()).isEqualTo("실리콘 웨이퍼-8인치");
        assertThat(sample.getAvgProdTime()).isEqualTo(0.5);
        assertThat(sample.getYield()).isEqualTo(0.92);
        assertThat(sample.getStock()).isEqualTo(350);
    }

    @Test
    @DisplayName("setter로 모든 필드를 변경할 수 있다")
    void setter로_모든_필드를_변경할_수_있다() {
        Sample sample = new Sample();
        sample.setSampleId("S-002");
        sample.setName("GaN 에피택셀-4인치");
        sample.setAvgProdTime(0.3);
        sample.setYield(0.78);
        sample.setStock(120);

        assertThat(sample.getSampleId()).isEqualTo("S-002");
        assertThat(sample.getName()).isEqualTo("GaN 에피택셀-4인치");
        assertThat(sample.getAvgProdTime()).isEqualTo(0.3);
        assertThat(sample.getYield()).isEqualTo(0.78);
        assertThat(sample.getStock()).isEqualTo(120);
    }
}
