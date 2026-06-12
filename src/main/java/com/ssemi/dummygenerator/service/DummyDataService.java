package com.ssemi.dummygenerator.service;

import com.ssemi.dummygenerator.generator.GeneratorConfig;
import com.ssemi.dummygenerator.generator.OrderGenerator;
import com.ssemi.dummygenerator.generator.SampleGenerator;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.model.Sample;
import com.ssemi.dummygenerator.repository.OrderRepository;
import com.ssemi.dummygenerator.repository.SampleRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DummyDataService {

    private final SampleGenerator sampleGenerator;
    private final OrderGenerator orderGenerator;
    private final SampleRepository sampleRepository;
    private final OrderRepository orderRepository;

    public DummyDataService(SampleGenerator sampleGenerator,
                            OrderGenerator orderGenerator,
                            SampleRepository sampleRepository,
                            OrderRepository orderRepository) {
        this.sampleGenerator = sampleGenerator;
        this.orderGenerator = orderGenerator;
        this.sampleRepository = sampleRepository;
        this.orderRepository = orderRepository;
    }

    public GenerationResult execute(GeneratorConfig config) {
        if (config.isReset()) {
            resetAll();
        }
        List<Sample> samples = generateAndSaveSamples(config.getSampleCount());
        List<String> sampleIds = samples.stream()
            .map(Sample::getSampleId)
            .collect(Collectors.toList());
        List<Order> orders = generateAndSaveOrders(config.getOrderCount(), sampleIds);

        return new GenerationResult(
            samples.size(),
            orders.size(),
            config.isReset(),
            LocalDateTime.now()
        );
    }

    private void resetAll() {
        orderRepository.deleteAll();
        sampleRepository.deleteAll();
    }

    private List<Sample> generateAndSaveSamples(int count) {
        List<Sample> samples = sampleGenerator.generate(count);
        return sampleRepository.saveAll(samples);
    }

    private List<Order> generateAndSaveOrders(int count, List<String> sampleIds) {
        List<Order> orders = orderGenerator.generate(count, sampleIds);
        return orderRepository.saveAll(orders);
    }
}
