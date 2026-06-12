package com.ssemi.dummygenerator;

import com.ssemi.dummygenerator.exception.DataGenerationException;
import com.ssemi.dummygenerator.generator.OrderGenerator;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.model.enums.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.*;

@DisplayName("OrderGenerator Dummy 데이터 생성 테스트")
class OrderGeneratorTest {

    static final List<String> SAMPLE_IDS = List.of("S-001", "S-002", "S-003", "S-004", "S-005");
    static final Pattern ORDER_ID_PATTERN = Pattern.compile("^ORD-\\d{8}-\\d{4}$");

    OrderGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new OrderGenerator(new Random(42));
    }

    @Test
    @DisplayName("지정한 건수만큼 주문을 생성한다")
    void 지정한_건수만큼_주문을_생성한다() {
        List<Order> orders = generator.generate(10, SAMPLE_IDS);
        assertThat(orders).hasSize(10);
    }

    @Test
    @DisplayName("orderId가 ORD-YYYYMMDD-NNNN 형식으로 생성된다")
    void orderId가_ORD_YYYYMMDD_NNNN_형식으로_생성된다() {
        List<Order> orders = generator.generate(5, SAMPLE_IDS);
        assertThat(orders).extracting(Order::getOrderId)
            .allSatisfy(id -> assertThat(id).matches(ORDER_ID_PATTERN));
    }

    @Test
    @DisplayName("sampleId는 전달된 목록 내의 값이어야 한다 (논리적 FK 보장)")
    void sampleId는_전달된_목록_내의_값이어야_한다() {
        List<Order> orders = generator.generate(50, SAMPLE_IDS);
        Set<String> validIds = Set.copyOf(SAMPLE_IDS);
        assertThat(orders).extracting(Order::getSampleId)
            .allSatisfy(id -> assertThat(validIds).contains(id));
    }

    @Test
    @DisplayName("customerName은 null이 아니고 비어있지 않다")
    void customerName은_null이_아니고_비어있지_않다() {
        List<Order> orders = generator.generate(10, SAMPLE_IDS);
        assertThat(orders).extracting(Order::getCustomerName)
            .allSatisfy(name -> assertThat(name).isNotNull().isNotEmpty());
    }

    @Test
    @DisplayName("quantity는 10 이상 500 이하 범위에 있다")
    void quantity는_10이상_500이하이다() {
        List<Order> orders = generator.generate(100, SAMPLE_IDS);
        assertThat(orders).extracting(Order::getQuantity)
            .allSatisfy(q -> assertThat(q).isBetween(10, 500));
    }

    @Test
    @DisplayName("모든 OrderStatus가 포함된다 (100건 이상 생성 시)")
    void 모든_OrderStatus가_포함된다() {
        List<Order> orders = generator.generate(100, SAMPLE_IDS);
        Set<OrderStatus> statuses = orders.stream().map(Order::getStatus).collect(Collectors.toSet());
        assertThat(statuses).containsExactlyInAnyOrder(OrderStatus.values());
    }

    @Test
    @DisplayName("각 상태 분포가 PRD 명세 ±5% 허용 오차 내에 있다")
    void 각_상태_분포가_PRD_허용_오차_내에_있다() {
        OrderGenerator largeGenerator = new OrderGenerator(new Random(99999));
        List<Order> orders = largeGenerator.generate(10_000, SAMPLE_IDS);

        Map<OrderStatus, Integer> counts = new EnumMap<>(OrderStatus.class);
        for (Order order : orders) {
            counts.merge(order.getStatus(), 1, Integer::sum);
        }

        int total = orders.size();
        assertDistribution(counts, total, OrderStatus.RESERVED, 0.10);
        assertDistribution(counts, total, OrderStatus.CONFIRMED, 0.25);
        assertDistribution(counts, total, OrderStatus.PRODUCING, 0.10);
        assertDistribution(counts, total, OrderStatus.RELEASE, 0.50);
        assertDistribution(counts, total, OrderStatus.REJECTED, 0.05);
    }

    @Test
    @DisplayName("count가 0 이하이면 DataGenerationException을 던진다")
    void count가_0이하이면_예외를_던진다() {
        assertThatThrownBy(() -> generator.generate(0, SAMPLE_IDS))
            .isInstanceOf(DataGenerationException.class);
    }

    @Test
    @DisplayName("sampleIds가 비어 있으면 DataGenerationException을 던진다")
    void sampleIds가_비어있으면_예외를_던진다() {
        assertThatThrownBy(() -> generator.generate(5, List.of()))
            .isInstanceOf(DataGenerationException.class);
    }

    @Test
    @DisplayName("기본 생성자로도 OrderGenerator를 생성할 수 있다")
    void 기본_생성자로_생성된다() {
        OrderGenerator defaultGenerator = new OrderGenerator();
        List<Order> orders = defaultGenerator.generate(3, SAMPLE_IDS);
        assertThat(orders).hasSize(3);
    }

    private void assertDistribution(Map<OrderStatus, Integer> counts, int total,
                                    OrderStatus status, double expected) {
        double actual = (double) counts.getOrDefault(status, 0) / total;
        assertThat(actual)
            .as("상태 %s: 실제 %.3f, 기대 %.2f ± 0.05", status, actual, expected)
            .isBetween(expected - 0.05, expected + 0.05);
    }
}
