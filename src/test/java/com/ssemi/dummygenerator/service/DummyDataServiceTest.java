package com.ssemi.dummygenerator.service;

import com.ssemi.dummygenerator.generator.GeneratorConfig;
import com.ssemi.dummygenerator.generator.OrderGenerator;
import com.ssemi.dummygenerator.generator.SampleGenerator;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.model.Sample;
import com.ssemi.dummygenerator.model.enums.OrderStatus;
import com.ssemi.dummygenerator.repository.OrderRepository;
import com.ssemi.dummygenerator.repository.SampleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DummyDataService 흐름 제어 테스트")
class DummyDataServiceTest {

    @Mock SampleGenerator sampleGenerator;
    @Mock OrderGenerator orderGenerator;
    @Mock SampleRepository sampleRepository;
    @Mock OrderRepository orderRepository;

    DummyDataService service;

    List<Sample> mockSamples;
    List<Order> mockOrders;

    @BeforeEach
    void setUp() {
        service = new DummyDataService(sampleGenerator, orderGenerator, sampleRepository, orderRepository);

        mockSamples = List.of(
            new Sample("S-001", "실리콘 웨이퍼", 0.5, 0.92, 350),
            new Sample("S-002", "GaN 에피택셀", 0.3, 0.78, 120)
        );
        mockOrders = List.of(
            new Order("ORD-20260612-0001", "S-001", "삼성전자", 250, OrderStatus.RELEASE),
            new Order("ORD-20260612-0002", "S-002", "SK하이닉스", 100, OrderStatus.CONFIRMED)
        );
    }

    @Test
    @DisplayName("reset 없이 실행하면 시료 생성 → 저장 → 주문 생성 → 저장 순서로 실행된다")
    void reset_없이_시료_생성_후_주문_생성한다() {
        GeneratorConfig config = new GeneratorConfig(2, 2, false);
        when(sampleGenerator.generate(2)).thenReturn(mockSamples);
        when(sampleRepository.saveAll(mockSamples)).thenReturn(mockSamples);
        when(orderGenerator.generate(anyInt(), anyList())).thenReturn(mockOrders);
        when(orderRepository.saveAll(mockOrders)).thenReturn(mockOrders);

        GenerationResult result = service.execute(config);

        InOrder inOrder = inOrder(sampleGenerator, sampleRepository, orderGenerator, orderRepository);
        inOrder.verify(sampleGenerator).generate(2);
        inOrder.verify(sampleRepository).saveAll(mockSamples);
        inOrder.verify(orderGenerator).generate(anyInt(), anyList());
        inOrder.verify(orderRepository).saveAll(mockOrders);

        assertThat(result.getSavedSampleCount()).isEqualTo(2);
        assertThat(result.getSavedOrderCount()).isEqualTo(2);
        assertThat(result.isResetPerformed()).isFalse();
        assertThat(result.getExecutedAt()).isNotNull();
    }

    @Test
    @DisplayName("reset 옵션 실행 시 주문 먼저 삭제 후 시료 삭제한다 (외래키 무결성)")
    void reset_실행시_주문_먼저_삭제_후_시료_삭제한다() {
        GeneratorConfig config = new GeneratorConfig(2, 2, true);
        when(sampleGenerator.generate(2)).thenReturn(mockSamples);
        when(sampleRepository.saveAll(mockSamples)).thenReturn(mockSamples);
        when(orderGenerator.generate(anyInt(), anyList())).thenReturn(mockOrders);
        when(orderRepository.saveAll(mockOrders)).thenReturn(mockOrders);

        service.execute(config);

        InOrder inOrder = inOrder(orderRepository, sampleRepository);
        inOrder.verify(orderRepository).deleteAll();
        inOrder.verify(sampleRepository).deleteAll();
    }

    @Test
    @DisplayName("reset 실행 시 GenerationResult의 resetPerformed가 true이다")
    void reset_실행시_resetPerformed가_true이다() {
        GeneratorConfig config = new GeneratorConfig(2, 2, true);
        when(sampleGenerator.generate(anyInt())).thenReturn(mockSamples);
        when(sampleRepository.saveAll(anyList())).thenReturn(mockSamples);
        when(orderGenerator.generate(anyInt(), anyList())).thenReturn(mockOrders);
        when(orderRepository.saveAll(anyList())).thenReturn(mockOrders);

        GenerationResult result = service.execute(config);

        assertThat(result.isResetPerformed()).isTrue();
    }

    @Test
    @DisplayName("생성된 sampleId 목록이 OrderGenerator에 전달된다")
    void 생성된_sampleId_목록이_OrderGenerator에_전달된다() {
        GeneratorConfig config = new GeneratorConfig(2, 2, false);
        when(sampleGenerator.generate(2)).thenReturn(mockSamples);
        when(sampleRepository.saveAll(mockSamples)).thenReturn(mockSamples);
        when(orderGenerator.generate(anyInt(), anyList())).thenReturn(mockOrders);
        when(orderRepository.saveAll(anyList())).thenReturn(mockOrders);

        service.execute(config);

        verify(orderGenerator).generate(eq(2), argThat(ids ->
            ids.containsAll(List.of("S-001", "S-002"))
        ));
    }
}
