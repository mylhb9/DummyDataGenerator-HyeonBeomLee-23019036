package com.ssemi.dummygenerator;

import com.ssemi.dummygenerator.exception.DataGenerationException;
import com.ssemi.dummygenerator.generator.SampleGenerator;
import com.ssemi.dummygenerator.model.Sample;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.*;

@DisplayName("SampleGenerator Dummy 데이터 생성 테스트")
class SampleGeneratorTest {

    SampleGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new SampleGenerator(new Random(42));
    }

    @Test
    @DisplayName("지정한 건수만큼 시료를 생성한다")
    void 지정한_건수만큼_시료를_생성한다() {
        List<Sample> samples = generator.generate(5);
        assertThat(samples).hasSize(5);
    }

    @Test
    @DisplayName("sampleId가 S-NNN 형식(3자리 제로패딩)으로 생성된다")
    void sampleId가_S_NNN_형식으로_생성된다() {
        List<Sample> samples = generator.generate(3);

        assertThat(samples.get(0).getSampleId()).isEqualTo("S-001");
        assertThat(samples.get(1).getSampleId()).isEqualTo("S-002");
        assertThat(samples.get(2).getSampleId()).isEqualTo("S-003");
    }

    @Test
    @DisplayName("생성된 sampleId는 중복이 없다")
    void 생성된_sampleId는_중복이_없다() {
        List<Sample> samples = generator.generate(10);
        Set<String> ids = samples.stream().map(Sample::getSampleId).collect(Collectors.toSet());
        assertThat(ids).hasSize(10);
    }

    @Test
    @DisplayName("name은 null이 아니고 비어있지 않다")
    void name은_null이_아니고_비어있지_않다() {
        List<Sample> samples = generator.generate(5);
        assertThat(samples).extracting(Sample::getName)
            .allSatisfy(name -> assertThat(name).isNotNull().isNotEmpty());
    }

    @Test
    @DisplayName("avgProdTime은 0.1 이상 1.0 이하 범위에 있다")
    void avgProdTime은_0_1이상_1_0이하이다() {
        List<Sample> samples = generator.generate(100);
        assertThat(samples).extracting(Sample::getAvgProdTime)
            .allSatisfy(t -> assertThat(t).isBetween(0.1, 1.0));
    }

    @Test
    @DisplayName("yield는 0.70 이상 0.99 이하 범위에 있다")
    void yield는_0_70이상_0_99이하이다() {
        List<Sample> samples = generator.generate(100);
        assertThat(samples).extracting(Sample::getYield)
            .allSatisfy(y -> assertThat(y).isBetween(0.70, 0.99));
    }

    @Test
    @DisplayName("stock은 0 이상 1000 이하 범위에 있다")
    void stock은_0이상_1000이하이다() {
        List<Sample> samples = generator.generate(100);
        assertThat(samples).extracting(Sample::getStock)
            .allSatisfy(s -> assertThat(s).isBetween(0, 1000));
    }

    @Test
    @DisplayName("count가 0 이하이면 DataGenerationException을 던진다")
    void count가_0이하이면_예외를_던진다() {
        assertThatThrownBy(() -> generator.generate(0))
            .isInstanceOf(DataGenerationException.class);

        assertThatThrownBy(() -> generator.generate(-1))
            .isInstanceOf(DataGenerationException.class);
    }

    @Test
    @DisplayName("기본 생성자로도 SampleGenerator를 생성할 수 있다")
    void 기본_생성자로_생성된다() {
        SampleGenerator defaultGenerator = new SampleGenerator();
        List<Sample> samples = defaultGenerator.generate(3);
        assertThat(samples).hasSize(3);
    }
}
