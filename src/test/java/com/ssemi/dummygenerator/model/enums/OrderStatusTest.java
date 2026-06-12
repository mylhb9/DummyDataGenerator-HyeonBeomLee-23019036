package com.ssemi.dummygenerator.model.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OrderStatus 가중치 분포 테스트")
class OrderStatusTest {

    @Test
    @DisplayName("모든 상태의 가중치 합은 100이다")
    void 총_가중치_합은_100이다() {
        int total = 0;
        for (OrderStatus status : OrderStatus.values()) {
            total += status.getWeight();
        }
        assertThat(total).isEqualTo(100);
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    @DisplayName("각 OrderStatus는 양수 가중치를 가진다")
    void 각_상태는_양수_가중치를_가진다(OrderStatus status) {
        assertThat(status.getWeight()).isPositive();
    }

    @Test
    @DisplayName("weightedRandom은 유효한 OrderStatus를 반환한다")
    void weightedRandom은_유효한_상태를_반환한다() {
        Random random = new Random(42);
        OrderStatus result = OrderStatus.weightedRandom(random);
        assertThat(result).isNotNull().isInstanceOf(OrderStatus.class);
    }

    @Test
    @DisplayName("RELEASE 상태가 가장 높은 비율로 선택된다 (≥45%)")
    void RELEASE_상태가_가장_높은_비율로_선택된다() {
        Random random = new Random(42);
        Map<OrderStatus, Integer> counts = new EnumMap<>(OrderStatus.class);
        int trials = 10_000;

        for (int i = 0; i < trials; i++) {
            counts.merge(OrderStatus.weightedRandom(random), 1, Integer::sum);
        }

        double ratio = (double) counts.getOrDefault(OrderStatus.RELEASE, 0) / trials;
        assertThat(ratio).isGreaterThanOrEqualTo(0.45);
    }

    @Test
    @DisplayName("REJECTED 상태가 가장 낮은 비율로 선택된다 (≤10%)")
    void REJECTED_상태가_가장_낮은_비율로_선택된다() {
        Random random = new Random(42);
        Map<OrderStatus, Integer> counts = new EnumMap<>(OrderStatus.class);
        int trials = 10_000;

        for (int i = 0; i < trials; i++) {
            counts.merge(OrderStatus.weightedRandom(random), 1, Integer::sum);
        }

        double ratio = (double) counts.getOrDefault(OrderStatus.REJECTED, 0) / trials;
        assertThat(ratio).isLessThanOrEqualTo(0.10);
    }

    @Test
    @DisplayName("각 상태 분포가 PRD 명세 ±5% 허용 오차 내에 있다")
    void 각_상태_분포가_PRD_허용_오차_내에_있다() {
        Random random = new Random(12345);
        Map<OrderStatus, Integer> counts = new EnumMap<>(OrderStatus.class);
        int trials = 100_000;

        for (int i = 0; i < trials; i++) {
            counts.merge(OrderStatus.weightedRandom(random), 1, Integer::sum);
        }

        assertDistribution(counts, trials, OrderStatus.RESERVED, 0.10);
        assertDistribution(counts, trials, OrderStatus.CONFIRMED, 0.25);
        assertDistribution(counts, trials, OrderStatus.PRODUCING, 0.10);
        assertDistribution(counts, trials, OrderStatus.RELEASE, 0.50);
        assertDistribution(counts, trials, OrderStatus.REJECTED, 0.05);
    }

    private void assertDistribution(Map<OrderStatus, Integer> counts, int trials,
                                    OrderStatus status, double expected) {
        double actual = (double) counts.getOrDefault(status, 0) / trials;
        assertThat(actual)
            .as("상태 %s: 실제 %.3f, 기대 %.2f ± 0.05", status, actual, expected)
            .isBetween(expected - 0.05, expected + 0.05);
    }
}
