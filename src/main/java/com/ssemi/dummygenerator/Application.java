package com.ssemi.dummygenerator;

import com.ssemi.dummygenerator.generator.GeneratorConfig;
import com.ssemi.dummygenerator.service.DummyDataService;
import com.ssemi.dummygenerator.service.GenerationResult;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.InputStream;
import java.util.Scanner;

@SpringBootApplication
public class Application implements CommandLineRunner {

    private final DummyDataService dummyDataService;
    private InputStream inputStream;

    public Application(DummyDataService dummyDataService) {
        this.dummyDataService = dummyDataService;
        this.inputStream = System.in;
    }

    public void setInputStream(InputStream inputStream) {
        this.inputStream = inputStream;
    }

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Override
    public void run(String... args) {
        GeneratorConfig config = parseArgs(args);

        if (config.isReset() && !confirmReset()) {
            System.out.println("취소되었습니다.");
            return;
        }

        GenerationResult result = dummyDataService.execute(config);
        printSummary(result);
    }

    GeneratorConfig parseArgs(String[] args) {
        int sampleCount = 10;
        int orderCount = 50;
        boolean reset = false;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--samples" -> sampleCount = Integer.parseInt(args[++i]);
                case "--orders"  -> orderCount  = Integer.parseInt(args[++i]);
                case "--reset"   -> reset = true;
                default -> { /* 미인식 인자는 무시 */ }
            }
        }
        return new GeneratorConfig(sampleCount, orderCount, reset);
    }

    boolean confirmReset() {
        System.out.print("기존 데이터를 모두 삭제합니다. 계속하시겠습니까? (Y/N): ");
        Scanner scanner = new Scanner(inputStream);
        String input = scanner.nextLine().trim().toUpperCase();
        return "Y".equals(input);
    }

    private void printSummary(GenerationResult result) {
        System.out.println("\n=== 생성 결과 요약 ===");
        System.out.printf("시료(Sample) : %d건 저장%n", result.getSavedSampleCount());
        System.out.printf("주문(Order)  : %d건 저장%n", result.getSavedOrderCount());
        if (result.isResetPerformed()) {
            System.out.println("기존 데이터 초기화 : 완료");
        }
        System.out.printf("실행 시각    : %s%n", result.getExecutedAt());
        System.out.println("====================");
    }
}
