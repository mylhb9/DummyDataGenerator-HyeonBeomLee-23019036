package com.ssemi.dummygenerator.model;

import com.ssemi.dummygenerator.model.enums.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Order 도메인 객체 테스트")
class OrderTest {

    @Test
    @DisplayName("기본 생성자로 Order를 생성할 수 있다")
    void 기본_생성자로_생성된다() {
        Order order = new Order();
        assertThat(order).isNotNull();
    }

    @Test
    @DisplayName("전체 생성자로 모든 필드가 초기화된다")
    void 전체_생성자로_모든_필드가_초기화된다() {
        Order order = new Order("ORD-20260612-0001", "S-001", "삼성전자 파운드리", 250, OrderStatus.RELEASE);

        assertThat(order.getOrderId()).isEqualTo("ORD-20260612-0001");
        assertThat(order.getSampleId()).isEqualTo("S-001");
        assertThat(order.getCustomerName()).isEqualTo("삼성전자 파운드리");
        assertThat(order.getQuantity()).isEqualTo(250);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.RELEASE);
    }

    @Test
    @DisplayName("setter로 모든 필드를 변경할 수 있다")
    void setter로_모든_필드를_변경할_수_있다() {
        Order order = new Order();
        order.setOrderId("ORD-20260612-0002");
        order.setSampleId("S-002");
        order.setCustomerName("SK하이닉스");
        order.setQuantity(100);
        order.setStatus(OrderStatus.CONFIRMED);

        assertThat(order.getOrderId()).isEqualTo("ORD-20260612-0002");
        assertThat(order.getSampleId()).isEqualTo("S-002");
        assertThat(order.getCustomerName()).isEqualTo("SK하이닉스");
        assertThat(order.getQuantity()).isEqualTo(100);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }
}
