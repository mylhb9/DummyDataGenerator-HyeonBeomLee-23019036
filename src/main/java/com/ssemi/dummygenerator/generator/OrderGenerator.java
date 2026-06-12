package com.ssemi.dummygenerator.generator;

import com.ssemi.dummygenerator.exception.DataGenerationException;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.model.enums.OrderStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class OrderGenerator {

    private static final List<String> CUSTOMERS = List.of(
        "LG이노텍", "SK하이닉스", "삼성전자 파운드리",
        "DB하이텍", "동운아나텍", "텔레칩스",
        "네패스", "하나마이크론", "SFA반도체"
    );

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final Random random;

    public OrderGenerator() {
        this.random = new Random();
    }

    public OrderGenerator(Random random) {
        this.random = random;
    }

    public List<Order> generate(int count, List<String> sampleIds) {
        if (count <= 0) {
            throw new DataGenerationException("생성 건수는 1 이상이어야 합니다: " + count);
        }
        if (sampleIds == null || sampleIds.isEmpty()) {
            throw new DataGenerationException("sampleId 목록이 비어 있어 주문을 생성할 수 없습니다.");
        }
        String today = LocalDate.now().format(DATE_FMT);
        List<Order> orders = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            orders.add(createOrder(i, today, sampleIds));
        }
        return orders;
    }

    private Order createOrder(int sequence, String date, List<String> sampleIds) {
        return new Order(
            String.format("ORD-%s-%04d", date, sequence),
            sampleIds.get(random.nextInt(sampleIds.size())),
            CUSTOMERS.get(random.nextInt(CUSTOMERS.size())),
            10 + random.nextInt(491),
            OrderStatus.weightedRandom(random)
        );
    }
}
