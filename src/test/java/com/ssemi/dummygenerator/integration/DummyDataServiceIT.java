package com.ssemi.dummygenerator.integration;

import com.ssemi.dummygenerator.generator.GeneratorConfig;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.model.Sample;
import com.ssemi.dummygenerator.repository.OrderRepository;
import com.ssemi.dummygenerator.repository.SampleRepository;
import com.ssemi.dummygenerator.service.DummyDataService;
import com.ssemi.dummygenerator.service.GenerationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(args = {"--samples", "1", "--orders", "1"})
@DisplayName("DummyDataService 통합 테스트")
class DummyDataServiceIT {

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

    @Nested
    @DisplayName("기본 데이터 생성")
    class BasicGeneration {

        @Test
        @DisplayName("시료 N건 생성 후 JSON 파일에 저장된다")
        void execute_generatesSamples_savedToJsonFile() {
            // given
            GeneratorConfig config = new GeneratorConfig(5, 1, false);

            // when
            GenerationResult result = dummyDataService.execute(config);

            // then
            assertThat(result.getSavedSampleCount()).isEqualTo(5);
            assertThat(sampleRepository.findAll()).hasSize(5);
        }

        @Test
        @DisplayName("주문 N건 생성 후 JSON 파일에 저장된다")
        void execute_generatesOrders_savedToJsonFile() {
            // given
            GeneratorConfig config = new GeneratorConfig(3, 10, false);

            // when
            GenerationResult result = dummyDataService.execute(config);

            // then
            assertThat(result.getSavedOrderCount()).isEqualTo(10);
            assertThat(orderRepository.findAll()).hasSize(10);
        }

        @Test
        @DisplayName("생성된 시료 ID가 S-NNN 형식을 준수한다")
        void execute_generatesSamples_sampleIdFollowsFormat() {
            // given
            GeneratorConfig config = new GeneratorConfig(5, 1, false);

            // when
            dummyDataService.execute(config);

            // then
            List<Sample> samples = sampleRepository.findAll();
            assertThat(samples).allMatch(s -> s.getSampleId().matches("S-\\d{3}"));
        }

        @Test
        @DisplayName("생성된 주문 ID가 ORD-YYYYMMDD-NNNN 형식을 준수한다")
        void execute_generatesOrders_orderIdFollowsFormat() {
            // given
            GeneratorConfig config = new GeneratorConfig(2, 5, false);

            // when
            dummyDataService.execute(config);

            // then
            List<Order> orders = orderRepository.findAll();
            assertThat(orders).allMatch(o -> o.getOrderId().matches("ORD-\\d{8}-\\d{4}"));
        }
    }

    @Nested
    @DisplayName("외래키 참조 무결성")
    class ReferentialIntegrity {

        @Test
        @DisplayName("모든 주문의 sampleId가 생성된 시료 ID 범위 내에 존재한다")
        void execute_allOrders_referencesValidSampleIds() {
            // given
            GeneratorConfig config = new GeneratorConfig(3, 15, false);

            // when
            dummyDataService.execute(config);

            // then
            Set<String> sampleIds = sampleRepository.findAll().stream()
                .map(Sample::getSampleId)
                .collect(Collectors.toSet());
            List<Order> orders = orderRepository.findAll();

            assertThat(orders).allMatch(order -> sampleIds.contains(order.getSampleId()));
        }

        @Test
        @DisplayName("sampleId로 주문을 조회하면 해당 시료의 주문만 반환된다")
        void findBySampleId_returnsOnlyMatchingOrders() {
            // given
            GeneratorConfig config = new GeneratorConfig(3, 30, false);
            dummyDataService.execute(config);

            String targetSampleId = sampleRepository.findAll().get(0).getSampleId();

            // when
            List<Order> ordersForSample = orderRepository.findBySampleId(targetSampleId);

            // then
            assertThat(ordersForSample).allMatch(o -> targetSampleId.equals(o.getSampleId()));
        }
    }

    @Nested
    @DisplayName("데이터 누적 저장")
    class Accumulation {

        @Test
        @DisplayName("reset 없이 반복 실행하면 데이터가 누적된다")
        void execute_withoutReset_accumulatesData() {
            // given
            GeneratorConfig firstConfig  = new GeneratorConfig(3, 5, false);
            GeneratorConfig secondConfig = new GeneratorConfig(2, 3, false);

            // when
            dummyDataService.execute(firstConfig);
            dummyDataService.execute(secondConfig);

            // then
            assertThat(sampleRepository.findAll()).hasSize(5); // 3 + 2
            assertThat(orderRepository.findAll()).hasSize(8);  // 5 + 3
        }
    }

    @Nested
    @DisplayName("reset 처리")
    class Reset {

        @Test
        @DisplayName("reset 실행 시 기존 데이터가 삭제되고 새 데이터만 존재한다")
        void execute_withReset_onlyNewDataExists() {
            // given
            dummyDataService.execute(new GeneratorConfig(5, 10, false));

            // when
            dummyDataService.execute(new GeneratorConfig(2, 3, true));

            // then
            assertThat(sampleRepository.findAll()).hasSize(2);
            assertThat(orderRepository.findAll()).hasSize(3);
        }

        @Test
        @DisplayName("reset 실행 결과에 resetPerformed가 true로 설정된다")
        void execute_withReset_resultContainsResetFlag() {
            // given
            GeneratorConfig config = new GeneratorConfig(1, 1, true);

            // when
            GenerationResult result = dummyDataService.execute(config);

            // then
            assertThat(result.isResetPerformed()).isTrue();
        }

        @Test
        @DisplayName("reset 후 새 주문의 sampleId가 초기화 후 생성된 시료만 참조한다")
        void execute_withReset_newOrdersReferenceOnlyNewSamples() {
            // given: 기존 데이터 (S-001~S-005)
            dummyDataService.execute(new GeneratorConfig(5, 20, false));

            // when: reset 후 새 데이터 (S-001~S-002)
            dummyDataService.execute(new GeneratorConfig(2, 5, true));

            // then
            Set<String> newSampleIds = sampleRepository.findAll().stream()
                .map(Sample::getSampleId)
                .collect(Collectors.toSet());
            List<Order> newOrders = orderRepository.findAll();

            assertThat(newSampleIds).hasSize(2);
            assertThat(newOrders).allMatch(o -> newSampleIds.contains(o.getSampleId()));
        }
    }
}
