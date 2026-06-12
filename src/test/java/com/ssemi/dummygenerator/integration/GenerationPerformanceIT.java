package com.ssemi.dummygenerator.integration;

import com.ssemi.dummygenerator.generator.GeneratorConfig;
import com.ssemi.dummygenerator.repository.OrderRepository;
import com.ssemi.dummygenerator.repository.SampleRepository;
import com.ssemi.dummygenerator.service.DummyDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTimeout;

@SpringBootTest(args = {"--samples", "1", "--orders", "1"})
@DisplayName("데이터 생성 성능 통합 테스트")
class GenerationPerformanceIT {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideStoragePaths(DynamicPropertyRegistry registry) {
        registry.add("storage.path.samples", () -> tempDir.resolve("samples.json").toString());
        registry.add("storage.path.orders", () -> tempDir.resolve("orders.json").toString());
    }

    @Autowired
    DummyDataService dummyDataService;

    @Autowired
    SampleRepository sampleRepository;

    @Autowired
    OrderRepository orderRepository;

    @BeforeEach
    void cleanUp() {
        orderRepository.deleteAll();
        sampleRepository.deleteAll();
    }

    @Test
    @DisplayName("시료 10건 + 주문 50건 생성이 5초 이내에 완료된다 (PRD 6.1)")
    void execute_10Samples50Orders_completesWithin5Seconds() {
        // given
        GeneratorConfig config = new GeneratorConfig(10, 50, false);

        // when / then
        assertTimeout(Duration.ofSeconds(5), () -> dummyDataService.execute(config));
    }

    @Test
    @DisplayName("reset 초기화 및 데이터 재생성이 3초 이내에 완료된다 (PRD 6.1)")
    void execute_withReset_completesWithin3Seconds() {
        // given: 초기화 대상 데이터 준비
        dummyDataService.execute(new GeneratorConfig(10, 50, false));

        // when / then
        assertTimeout(Duration.ofSeconds(3), () ->
            dummyDataService.execute(new GeneratorConfig(1, 1, true))
        );
    }
}
