package com.ssemi.dummygenerator.generator;

import com.ssemi.dummygenerator.exception.DataGenerationException;
import com.ssemi.dummygenerator.model.Sample;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class SampleGenerator {

    private static final List<String> SAMPLE_NAMES = List.of(
        "실리콘 웨이퍼-8인치",
        "GaN 에피택셀-4인치",
        "SiC 파워기판-6인치",
        "포토레지스트-PR7",
        "산화막 웨이퍼-SiO2",
        "AlGaN/GaN HEMT 시료",
        "InP HBT 기판 시료",
        "SiGe BiCMOS 기판",
        "GaAs pHEMT 시료",
        "질화갈륨 LED 에피"
    );

    private final Random random;

    public SampleGenerator() {
        this.random = new Random();
    }

    public SampleGenerator(Random random) {
        this.random = random;
    }

    public List<Sample> generate(int count) {
        if (count <= 0) {
            throw new DataGenerationException("생성 건수는 1 이상이어야 합니다: " + count);
        }
        List<Sample> samples = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            samples.add(createSample(i));
        }
        return samples;
    }

    private Sample createSample(int sequence) {
        return new Sample(
            String.format("S-%03d", sequence),
            SAMPLE_NAMES.get(random.nextInt(SAMPLE_NAMES.size())),
            roundToTwo(0.1 + random.nextDouble() * 0.9),
            roundToTwo(0.70 + random.nextDouble() * 0.29),
            random.nextInt(1001)
        );
    }

    private double roundToTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
