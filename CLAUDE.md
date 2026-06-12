# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# 전체 빌드 (컴파일 + 테스트 + JaCoCo 리포트)
./gradlew build

# 테스트 전체 실행
./gradlew test

# 단일 테스트 클래스 실행
./gradlew test --tests "com.ssemi.dummygenerator.service.DummyDataServiceTest"

# 단일 테스트 메서드 실행
./gradlew test --tests "com.ssemi.dummygenerator.service.DummyDataServiceTest.reset_없이_시료_생성_후_주문_생성한다"

# 통합 테스트만 실행
./gradlew test --tests "com.ssemi.dummygenerator.integration.*"

# JaCoCo 커버리지 리포트 생성 (build/reports/jacoco/test/html/index.html)
./gradlew jacocoTestReport

# 커버리지 100% 검증
./gradlew jacocoTestCoverageVerification

# 애플리케이션 실행
./gradlew bootRun --args="--samples 5 --orders 20"
./gradlew bootRun --args="--samples 5 --orders 20 --reset"
```

## Architecture

Spring Boot CommandLineRunner 기반 CLI 도구. 웹 레이어 없이 `Application` → `DummyDataService` → Generator + Repository 레이어로 구성된다.

### 실행 흐름

```
Application.run(args)
  └── parseArgs() → GeneratorConfig (sampleCount, orderCount, reset)
  └── confirmReset() → System.in에서 Y/N 입력 대기 (--reset 시만)
  └── DummyDataService.execute(config)
        ├── [reset=true] orderRepository.deleteAll() → sampleRepository.deleteAll()
        ├── SampleGenerator.generate(n) → sampleRepository.saveAll()
        ├── OrderGenerator.generate(m, sampleIds) → orderRepository.saveAll()
        └── GenerationResult 반환
```

### 핵심 설계 결정

**Write-then-Rename 원자적 쓰기**: `JsonSampleRepository`/`JsonOrderRepository`는 직접 파일에 쓰지 않고 동일 파티션의 임시 파일에 쓴 뒤 `Files.move(REPLACE_EXISTING, ATOMIC_MOVE)`로 교체한다. 쓰기 중 프로세스 종료 시 파일 손상 방지가 목적.

**논리적 FK**: `Order.sampleId`는 RDB 외래키 없이 `samples.json`의 `sampleId` 값을 참조한다. reset 처리 순서(`orders` 먼저 삭제 → `samples` 삭제)가 이 무결성을 보장한다.

**Repository 인터페이스 분리**: `DummyDataService`는 `SampleRepository`/`OrderRepository` 인터페이스에만 의존. 현재 구현체는 JSON 파일(`JsonSampleRepository`, `JsonOrderRepository`)이며 교체 가능.

**Generator 순수 생성 책임**: Generator 클래스는 저장소에 접근하지 않는다. `Random` 시드 주입 생성자를 제공해 테스트에서 결정적 결과를 생성한다.

### 파일 저장소

`application.properties`의 `storage.path.samples`/`storage.path.orders`로 경로 설정. 기본값: `data/samples.json`, `data/orders.json`.

### 테스트 구조

- **단위 테스트**: Mockito 기반, 파일 I/O 없음. `src/test/java/com/ssemi/dummygenerator/` 하위에 메인 소스와 동일 패키지 구조.
- **통합 테스트** (`integration/` 패키지, `IT` 접미사): `@SpringBootTest` + `@DynamicPropertySource` + `@TempDir static`으로 실제 파일 I/O를 임시 디렉토리에 격리. 각 테스트 메서드 전 `@BeforeEach`에서 `deleteAll()`로 초기화.
- **커버리지**: JaCoCo로 라인/브랜치 100% 강제 (`jacocoTestCoverageVerification`).

`Application.setInputStream()`은 `System.in` 대신 임의 스트림을 주입하기 위한 테스트용 세터다 (`confirmReset()` 테스트 시 사용).
