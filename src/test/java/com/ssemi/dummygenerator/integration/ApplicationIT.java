package com.ssemi.dummygenerator.integration;

import com.ssemi.dummygenerator.Application;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.model.Sample;
import com.ssemi.dummygenerator.repository.OrderRepository;
import com.ssemi.dummygenerator.repository.SampleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(args = {"--samples", "1", "--orders", "1"})
@DisplayName("Application CLI 통합 테스트 (End-to-End)")
class ApplicationIT {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideStoragePaths(DynamicPropertyRegistry registry) {
        registry.add("storage.path.samples", () -> tempDir.resolve("samples.json").toString());
        registry.add("storage.path.orders", () -> tempDir.resolve("orders.json").toString());
    }

    @Autowired
    Application application;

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
    @DisplayName("--samples 3 --orders 10 실행 후 JSON 파일에 정확한 건수가 저장된다")
    void run_samples3Orders10_savesCorrectCountToJsonFiles() throws Exception {
        // given / when
        application.run("--samples", "3", "--orders", "10");

        // then
        assertThat(sampleRepository.findAll()).hasSize(3);
        assertThat(orderRepository.findAll()).hasSize(10);
    }

    @Test
    @DisplayName("인자 없이 실행 시 기본값(시료 10건, 주문 50건)으로 저장된다")
    void run_noArgs_savesDefaultCounts() throws Exception {
        // given / when
        application.run();

        // then
        assertThat(sampleRepository.findAll()).hasSize(10);
        assertThat(orderRepository.findAll()).hasSize(50);
    }

    @Test
    @DisplayName("--reset Y 실행 후 기존 데이터가 삭제되고 새 데이터만 존재한다")
    void run_withResetConfirmY_deletesOldDataAndSavesNew() throws Exception {
        // given: 기존 데이터 생성
        application.run("--samples", "5", "--orders", "20");

        // when: reset Y 입력 후 재실행
        application.setInputStream(new ByteArrayInputStream("Y\n".getBytes()));
        application.run("--samples", "2", "--orders", "5", "--reset");

        // then: 새 데이터만 존재
        assertThat(sampleRepository.findAll()).hasSize(2);
        assertThat(orderRepository.findAll()).hasSize(5);
    }

    @Test
    @DisplayName("--reset N 입력 시 기존 데이터가 그대로 유지된다")
    void run_withResetConfirmN_keepsPreviousData() throws Exception {
        // given: 기존 데이터 생성
        application.run("--samples", "3", "--orders", "9");

        // when: reset 거부
        application.setInputStream(new ByteArrayInputStream("N\n".getBytes()));
        application.run("--samples", "2", "--orders", "5", "--reset");

        // then: 원래 데이터 유지
        assertThat(sampleRepository.findAll()).hasSize(3);
        assertThat(orderRepository.findAll()).hasSize(9);
    }

    @Test
    @DisplayName("--reset Y 실행 후 새 주문의 sampleId가 새로 생성된 시료만 참조한다")
    void run_withResetConfirmY_newOrdersReferenceNewSamplesOnly() throws Exception {
        // given: 기존 데이터 (S-001~S-005)
        application.run("--samples", "5", "--orders", "20");

        // when: reset 후 새 데이터 (S-001~S-002)
        application.setInputStream(new ByteArrayInputStream("Y\n".getBytes()));
        application.run("--samples", "2", "--orders", "5", "--reset");

        // then
        Set<String> newSampleIds = sampleRepository.findAll().stream()
            .map(Sample::getSampleId)
            .collect(Collectors.toSet());
        List<Order> newOrders = orderRepository.findAll();

        assertThat(newSampleIds).hasSize(2);
        assertThat(newOrders).allMatch(o -> newSampleIds.contains(o.getSampleId()));
    }
}
