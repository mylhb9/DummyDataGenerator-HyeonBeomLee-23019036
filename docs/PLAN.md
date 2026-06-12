# PLAN: DummyDataGenerator

> 기반 PRD: `docs/PRD.md` (v1.0.0)
> 작성일: 2026-06-12
> 총 개발 기간: 2주
> 팀 규모: 1명 (개발자)

---

## Executive Summary

DummyDataGenerator는 SampleOrderSystem 테스트 환경 구성을 위한 CLI 기반 Dummy 데이터 생성 도구다.
시료(Sample) 10건 + 주문(Order) 50건을 JSON 파일 저장소에 5초 이내 삽입하는 것이 핵심 검증 목표이며,
TDD(RED → GREEN → REVIEW) 방식으로 개발하여 단위 테스트 커버리지 100%를 달성한다.

---

## 목차

1. [기술 스택](#기술-스택)
2. [기술 아키텍처](#기술-아키텍처)
3. [Phase 계획 개요](#phase-계획-개요)
4. [주차별 상세 계획](#주차별-상세-계획)
5. [의존성 맵](#의존성-맵)
6. [리스크 대응 계획](#리스크-대응-계획)
7. [전체 태스크 목록](#전체-태스크-목록-master-backlog)

---

## 기술 스택

| 레이어 | 기술 | 선택 이유 |
|--------|------|-----------|
| Runtime | Java 17+ | Spring Boot 3.x 최소 요구 버전 |
| Framework | Spring Boot 3.x | CLI CommandLineRunner + DI 컨테이너 |
| Storage | JSON 파일 (Jackson ObjectMapper) | 경량 PoC 목적, 외부 DB 불필요 — [검토 필요: PRD 3.1.3·6.3은 DataPersistence PoC의 Repository 인터페이스 재사용을 명시. 실제 DataPersistence PoC 저장소가 없으므로 동일 인터페이스 계약을 준수하는 JSON 구현체로 대체하는 것으로 해석함. 추후 DataPersistence PoC 연동 시 구현체 교체 필요] |
| CLI | Spring Boot CommandLineRunner + Args | 표준 CLI 진입점 패턴 |
| Test | JUnit 5 + Mockito + AssertJ | TDD 100% 커버리지 목표 |
| Build | Gradle | Spring Boot 표준 빌드 도구 |
| Frontend | 없음 | CLI 전용 도구 |

---

## 기술 아키텍처

### 패키지 구조 (파일 트리)

```
src/main/java/com/ssemi/dummygenerator/
├── Application.java                        -- CommandLineRunner, CLI 인자 파싱
├── model/
│   ├── Sample.java                         -- 시료 도메인 객체
│   ├── Order.java                          -- 주문 도메인 객체
│   └── enums/
│       └── OrderStatus.java               -- 주문 상태 enum + 가중치 분포
├── repository/
│   ├── SampleRepository.java              -- 시료 저장소 인터페이스
│   ├── OrderRepository.java               -- 주문 저장소 인터페이스
│   └── json/
│       ├── JsonSampleRepository.java      -- JSON 파일 기반 시료 영속화
│       └── JsonOrderRepository.java       -- JSON 파일 기반 주문 영속화
├── generator/
│   ├── SampleGenerator.java               -- 시료 Dummy 데이터 생성 전용
│   ├── OrderGenerator.java                -- 주문 Dummy 데이터 생성 전용
│   └── GeneratorConfig.java               -- CLI 인자 기반 설정값 VO
├── service/
│   ├── DummyDataService.java              -- 생성 → 저장 흐름 제어
│   └── GenerationResult.java             -- 서비스 실행 결과 VO
├── config/
│   └── JacksonConfig.java                 -- ObjectMapper 전역 설정
└── exception/
    ├── DataGenerationException.java       -- Generator 레이어 예외
    ├── RepositoryException.java           -- Repository 레이어 예외
    └── FileStorageException.java          -- 파일 I/O 특화 예외

src/test/java/com/ssemi/dummygenerator/
├── generator/
│   ├── SampleGeneratorTest.java
│   └── OrderGeneratorTest.java
├── repository/json/
│   ├── JsonSampleRepositoryTest.java
│   └── JsonOrderRepositoryTest.java
└── service/
    └── DummyDataServiceTest.java

data/
├── samples.json                            -- 시료 데이터 저장소
└── orders.json                             -- 주문 데이터 저장소
```

---

### 클래스 책임 및 메서드 시그니처

#### Model 레이어

**`Sample.java`** — 시료 도메인 객체, Jackson 직렬화 대상

| 필드 | 타입 | 제약 |
|------|------|------|
| sampleId | String | S-001 형식 (S- 접두사 + 3자리 제로패딩 순번), 고유 |
| name | String | 반도체 시료명 |
| avgProdTime | double | 0.1 ~ 1.0 |
| yield | double | 0.70 ~ 0.99 |
| stock | int | 0 ~ 1000 |

**`Order.java`** — 주문 도메인 객체, sampleId 논리적 FK 참조

| 필드 | 타입 | 제약 |
|------|------|------|
| orderId | String | ORD-YYYYMMDD-NNNN 포맷, 고유 |
| sampleId | String | samples.json의 sampleId 참조 |
| customerName | String | 가상 고객사명 |
| quantity | int | 10 ~ 500 |
| status | OrderStatus | 가중치 기반 랜덤 분포 |

**`OrderStatus.java`** — 주문 상태 enum + 가중치 분포 정의

| 값 | 가중치 | 실제 분포 |
|----|--------|-----------|
| RESERVED | 10 | 10% |
| CONFIRMED | 25 | 25% |
| PRODUCING | 10 | 10% |
| RELEASE | 50 | 50% |
| REJECTED | 5 | 5% |

주요 메서드:
```java
public static OrderStatus weightedRandom(Random random)  // 가중치 기반 랜덤 선택
public int getWeight()
```

---

#### Repository 인터페이스 계약

**`SampleRepository.java`**

```java
List<Sample>       findAll()
Sample             save(Sample sample)
List<Sample>       saveAll(List<Sample> samples)
void               deleteAll()
Optional<Sample>   findById(String sampleId)
```

**`OrderRepository.java`**

```java
List<Order>  findAll()
Order        save(Order order)
List<Order>  saveAll(List<Order> orders)
void         deleteAll()
List<Order>  findBySampleId(String sampleId)
```

---

#### Generator 레이어

**`SampleGenerator.java`** — 생성 책임만, 저장 책임 없음

```java
List<Sample> generate(int count)                          // N개 시료 목록 생성
SampleGenerator(Random random)                           // 테스트용 시드 주입 생성자
```

**`OrderGenerator.java`** — 생성 책임만, 기존 sampleId 목록 참조

```java
List<Order>  generate(int count, List<String> sampleIds)  // M개 주문 목록 생성
OrderGenerator(Random random)                             // 테스트용 시드 주입 생성자
```

**`GeneratorConfig.java`** — CLI 인자 기반 불변 설정값 VO

```java
int     getSampleCount()     // --samples N (기본값 10)
int     getOrderCount()      // --orders M  (기본값 50)
boolean isReset()            // --reset 플래그
static GeneratorConfig defaults()
```

---

#### Service 레이어

**`DummyDataService.java`** — 유일한 흐름 제어 지점

```java
GenerationResult execute(GeneratorConfig config)          // 전체 실행 진입점
private void         resetAll()                           // 주문 → 시료 순 삭제
private List<Sample> generateAndSaveSamples(int count)
private List<Order>  generateAndSaveOrders(int count, List<String> sampleIds)
```

**`GenerationResult.java`** — 서비스 실행 결과 VO

```java
int           savedSampleCount
int           savedOrderCount
boolean       resetPerformed
LocalDateTime executedAt
```

---

#### JSON 저장소 원자적 쓰기 전략 (Write-then-Rename)

```
1. 데이터 직렬화 → JSON String
2. 동일 파티션에 임시 파일 생성 (data/*.tmp)
3. 임시 파일에 쓰기
4. Files.move(REPLACE_EXISTING, ATOMIC_MOVE)  ← OS 레벨 rename()
[실패 시] finally 블록에서 임시 파일 정리 → FileStorageException throw
```

**Reset 처리 순서** (외래키 무결성 준수):
```
1. orders.json 초기화 (빈 배열) → 실패 시 전체 중단
2. samples.json 초기화
3. Sample 생성 및 저장
4. Order 생성 및 저장
```

---

#### 의존성 흐름도

```
Application.java (CommandLineRunner)
    │ depends on
    ▼
DummyDataService
    ├── depends on → SampleGenerator, OrderGenerator  (생성 책임)
    └── depends on → SampleRepository, OrderRepository (인터페이스)
                          │ implements
                          ▼
                    JsonSampleRepository, JsonOrderRepository
                          │ uses
                          ▼
                    Jackson ObjectMapper + Java NIO

[규칙]
- Service → Repository 인터페이스만 의존 (구현체 비의존)
- Generator → Model만 의존 (Repository 접근 금지 — 순수 생성 책임)
- Application → Service만 의존 (하위 레이어 직접 접근 금지)
```

---

#### 예외 처리 계층

```
RuntimeException
├── DataGenerationException     Generator 레이어 — 유효하지 않은 입력값
└── RepositoryException         Repository 레이어 — 데이터 접근 실패
    └── FileStorageException    파일 I/O 특화 — 읽기/쓰기/이동 실패

[Application 최상위 catch]
모든 예외 → 사용자 친화적 메시지 출력 → System.exit(1)
```

---

#### JSON 파일 스키마

**`data/samples.json`** 예시:
```json
[
  {
    "sampleId": "S-001",
    "name": "실리콘 웨이퍼-8인치",
    "avgProdTime": 0.5,
    "yield": 0.92,
    "stock": 350
  }
]
```

**`data/orders.json`** 예시:
```json
[
  {
    "orderId": "ORD-20260612-0001",
    "sampleId": "S-001",
    "customerName": "삼성전자 파운드리",
    "quantity": 250,
    "status": "RELEASE"
  }
]
```

---

#### `application.properties` 설정

```properties
storage.path.samples=data/samples.json
storage.path.orders=data/orders.json
generator.default.sample-count=10
generator.default.order-count=50
logging.level.com.ssemi.dummygenerator=INFO
```

---

## Phase 계획 개요

| Phase | 기간 | 목표 | 포함 기능 |
|-------|------|------|-----------|
| Phase 1 | W1 D1~D2 | 프로젝트 골격 + 공통 모듈 | SCAFFOLD, SHARED (Model, Repository) |
| Phase 2 | W1 D3~D4 | TDD RED — 테스트 먼저 작성 | TEST (SampleGenerator, OrderGenerator, Repository) |
| Phase 3 | W2 D1~D2 | TDD GREEN — Generator + Service 구현 | FEATURE (Generator, Service) |
| Phase 4 | W2 D3 | CLI + Reset + 결과 출력 | FEATURE (Application, Reset, Summary) |
| Phase 5 | W2 D4 | TDD REVIEW — 리팩터링 + 커버리지 검증 | TEST (Service, Application, 최종 점검) |

---

## 주차별 상세 계획

### 1주차: 골격 구성 + 공통 모듈 + TDD RED

**목표**: 프로젝트 구조 완성, Model/Repository 공통 모듈 구현, Generator/Service 테스트 먼저 작성 (RED 상태)

---

#### 단계 1 — SCAFFOLD (최우선 완료)

| ID | 태스크 | 레이어 | 일수 | 의존성 | 구현 가이드 |
|----|--------|--------|------|--------|------------|
| SCAFFOLD-01 | 프로젝트 초기화 및 build.gradle 설정 | 환경설정 | 0.5 | - | `build.gradle`: spring-boot-starter, jackson-databind, junit5, mockito 의존성 추가 |
| SCAFFOLD-02 | 패키지 디렉토리 구조 생성 | 환경설정 | 0.5 | SCAFFOLD-01 | `model`, `model/enums`, `repository`, `repository/json`, `generator`, `service`, `config`, `exception` 패키지 생성 |
| SCAFFOLD-03 | application.properties 작성 | 환경설정 | 0.5 | SCAFFOLD-01 | `storage.path.samples/orders`, `generator.default.*` 설정값 정의 |
| SCAFFOLD-04 | data/ 디렉토리 및 초기 JSON 파일 생성 | 환경설정 | 0.5 | SCAFFOLD-01 | `data/samples.json`, `data/orders.json` 초기값 `[]` 로 생성 |

**Definition of Done:**
- [ ] `./gradlew build` 성공 (빈 테스트 포함)
- [ ] `data/samples.json`, `data/orders.json` 파일 존재
- [ ] 모든 패키지 디렉토리 생성 완료

---

#### 단계 2 — SHARED (SCAFFOLD 완료 후)

| ID | 태스크 | 레이어 | 일수 | 의존성 | 구현 가이드 |
|----|--------|--------|------|--------|------------|
| SHARED-01 | `Sample.java` 모델 구현 | SHARED | 0.5 | SCAFFOLD-02 | `model/Sample.java`: 5개 필드, Jackson 어노테이션, 기본/전체 생성자, Getter/Setter |
| SHARED-02 | `Order.java` 모델 구현 | SHARED | 0.5 | SCAFFOLD-02 | `model/Order.java`: 5개 필드, OrderStatus 참조, Jackson 어노테이션 |
| SHARED-03 | `OrderStatus.java` enum 구현 | SHARED | 0.5 | SCAFFOLD-02 | `model/enums/OrderStatus.java`: 가중치 필드 + `weightedRandom(Random)` 팩토리 메서드 |
| SHARED-04 | 예외 클래스 3종 구현 | SHARED | 0.5 | SCAFFOLD-02 | `exception/` 하위: `DataGenerationException`, `RepositoryException`, `FileStorageException(Path targetFile)` |
| SHARED-05 | `SampleRepository.java` 인터페이스 정의 | SHARED | 0.5 | SHARED-01 | `repository/SampleRepository.java`: 5개 메서드 시그니처 |
| SHARED-06 | `OrderRepository.java` 인터페이스 정의 | SHARED | 0.5 | SHARED-02 | `repository/OrderRepository.java`: 5개 메서드 시그니처 |
| SHARED-07 | `JacksonConfig.java` 구현 | SHARED | 0.5 | SCAFFOLD-01 | `config/JacksonConfig.java`: `@Bean ObjectMapper` — `WRITE_DATES_AS_TIMESTAMPS` 비활성화 |
| SHARED-08 | `JsonSampleRepository.java` 구현 | SHARED | 1.0 | SHARED-05, SHARED-07 | Write-then-Rename 패턴, `@Value storage.path.samples`, `Files.createTempFile` → `ATOMIC_MOVE` |
| SHARED-09 | `JsonOrderRepository.java` 구현 | SHARED | 1.0 | SHARED-06, SHARED-07 | 동일 Write-then-Rename 패턴 적용 |
| SHARED-10 | `GeneratorConfig.java` 구현 | SHARED | 0.5 | SCAFFOLD-02 | 불변 VO: sampleCount(기본 10), orderCount(기본 50), reset(기본 false), `defaults()` 팩토리 |
| SHARED-11 | `GenerationResult.java` 구현 | SHARED | 0.5 | SCAFFOLD-02 | 불변 VO: savedSampleCount, savedOrderCount, resetPerformed, executedAt |

**Definition of Done:**
- [ ] 모든 SHARED 클래스 컴파일 성공
- [ ] `JsonSampleRepository`, `JsonOrderRepository` 통합 동작 수동 확인
- [ ] `data/samples.json` 원자적 쓰기 후 파일 정합성 확인

---

#### 단계 3 — TDD RED (테스트 먼저 작성)

> ⚠️ **TDD 규칙**: 구현 코드 없이 테스트만 작성. 모두 컴파일 실패 또는 테스트 실패 상태(RED)여야 한다.

| ID | 태스크 | 레이어 | 일수 | 의존성 | 구현 가이드 |
|----|--------|--------|------|--------|------------|
| TEST-RED-01 | `SampleGeneratorTest.java` 작성 | TEST | 0.5 | SHARED-01, SHARED-10 | 검증: `generate(5)` 결과 크기=5, sampleId 포맷 `S-001` 형식(3자리 제로패딩), avgProdTime 범위 0.1~1.0, yield 범위 0.70~0.99, stock 범위 0~1000, 중복 ID 없음 |
| TEST-RED-02 | `OrderGeneratorTest.java` 작성 | TEST | 0.5 | SHARED-02, SHARED-03 | 검증: `generate(100, sampleIds)` 크기=100, orderId 포맷, quantity 범위 10~500, sampleId가 전달된 목록 내 존재, 상태 분포 허용 오차 ±5% |
| TEST-RED-03 | `JsonSampleRepositoryTest.java` 작성 | TEST | 0.5 | SHARED-08 | 검증: 임시 디렉토리 격리, saveAll 후 findAll 동일성, deleteAll 후 빈 목록, findById 존재/미존재 |
| TEST-RED-04 | `JsonOrderRepositoryTest.java` 작성 | TEST | 0.5 | SHARED-09 | 검증: saveAll 후 findAll, findBySampleId 필터링, deleteAll 후 빈 목록 |
| TEST-RED-05 | `DummyDataServiceTest.java` 작성 | TEST | 1.0 | SHARED-11 | Mock: SampleGenerator, OrderGenerator, SampleRepository, OrderRepository. 검증: execute() 흐름 순서, reset 시 deleteAll 호출 순서, GenerationResult 값 |

**Definition of Done (RED):**
- [ ] 모든 테스트 클래스 컴파일 성공
- [ ] `./gradlew test` 실행 시 테스트 실패(RED) 상태 확인
- [ ] SampleGenerator, OrderGenerator 구현 클래스 아직 없음

---

### 2주차: TDD GREEN + CLI 구현 + REVIEW

**목표**: Generator/Service/Application 구현(GREEN), 리팩터링(REVIEW), 커버리지 100% 달성

---

#### 단계 4 — FEATURE (SHARED + RED 완료 후)

| ID | 태스크 | 레이어 | 일수 | 의존성 | 구현 가이드 |
|----|--------|--------|------|--------|------------|
| FEATURE-01 | `SampleGenerator.java` 구현 (GREEN) | FEATURE | 1.0 | TEST-RED-01 | `generate(int count)`: sequence 기반 S-001 형식(3자리 제로패딩, `String.format("S-%03d", n)`) ID 생성, PRD 4.1 고정 시료명 목록 활용, Random 시드 주입 생성자 제공 |
| FEATURE-02 | `OrderGenerator.java` 구현 (GREEN) | FEATURE | 1.0 | TEST-RED-02 | `generate(int count, List<String> sampleIds)`: ORD-YYYYMMDD-NNNN 포맷, `OrderStatus.weightedRandom()` 활용, PRD 4.2 가상 고객사 목록 |
| FEATURE-03 | `DummyDataService.java` 구현 (GREEN) | FEATURE | 1.0 | TEST-RED-05, FEATURE-01, FEATURE-02 | `execute()`: reset → generateAndSaveSamples → sampleId 목록 추출 → generateAndSaveOrders → GenerationResult 반환. reset 시 orders 먼저 deleteAll |
| FEATURE-04 | reset 확인 프롬프트 구현 | FEATURE | 0.5 | FEATURE-03 | `DummyDataService` 또는 `Application`에서 `--reset` 시 "기존 데이터를 삭제합니다. 계속하시겠습니까? (Y/N)" 출력, N 입력 시 중단 |
| FEATURE-05 | `Application.java` 구현 (CommandLineRunner) | FEATURE | 1.0 | FEATURE-03 | `parseArgs(String[] args)`: `--samples N`, `--orders M`, `--reset` 파싱 → `GeneratorConfig` 생성 → `dummyDataService.execute()` 호출 |
| FEATURE-06 | 생성 결과 요약 출력 구현 | FEATURE | 0.5 | FEATURE-05 | `GenerationResult` 기반 콘솔 출력: 총 건수, 상태별 주문 건수, 실행 시간 |

**Definition of Done (GREEN):**
- [ ] `./gradlew test` 전체 통과 (GREEN 상태)
- [ ] `./gradlew run --args="--samples 5 --orders 20"` 정상 실행
- [ ] `data/samples.json`, `data/orders.json` 데이터 정합성 확인

---

#### 단계 5 — TDD REVIEW (리팩터링 + 커버리지 검증)

| ID | 태스크 | 레이어 | 일수 | 의존성 | 구현 가이드 |
|----|--------|--------|------|--------|------------|
| TEST-REVIEW-01 | 커버리지 측정 및 누락 케이스 보완 | TEST | 0.5 | FEATURE-01~06 | `./gradlew jacocoTestReport`: 미커버 브랜치 확인 후 엣지 케이스 테스트 추가 (count=0 예외, 빈 sampleIds 예외, 파일 I/O 실패 시나리오) |
| TEST-REVIEW-02 | `Application` 통합 테스트 작성 | TEST | 0.5 | FEATURE-05 | `@SpringBootTest`: `--reset --samples 3 --orders 10` 실행 후 JSON 파일 검증 |
| TEST-REVIEW-03 | 성능 검증 (생성 5초, 초기화 3초 기준) | TEST | 0.5 | FEATURE-05 | `--samples 10 --orders 50` 실행 시간 측정 → 5초 초과 시 실패 처리. `--reset` 초기화 처리 시간 측정 → 3초 초과 시 로그 출력 (PRD 6.1 기준) |
| TEST-REVIEW-04 | 코드 리팩터링 (SRP 준수 점검) | FEATURE | 0.5 | 모든 GREEN | Generator → 생성만, Service → 흐름 제어만, Repository → 영속화만 확인. 책임 혼재 제거 |
| TEST-REVIEW-05 | JaCoCo 커버리지 100% 최종 확인 | TEST | 0.5 | TEST-REVIEW-01~04 | `build/reports/jacoco/test/html/index.html` 열어 라인/브랜치 커버리지 100% 확인 |

**Definition of Done (최종):**
- [ ] 시료 Dummy Data N건 생성 및 JSON 저장소 삽입 정상 동작 (삽입 성공률 100%)
- [ ] 주문 Dummy Data M건 생성 (모든 상태 포함) 및 JSON 저장소 삽입 정상 동작
- [ ] `--reset` 옵션 정상 동작 (확인 프롬프트 포함, 기존 데이터 보호 확인)
- [ ] 생성 결과 요약 (총 건수, 상태별 건수) 출력 확인
- [ ] JaCoCo 단위 테스트 커버리지 100% 달성
- [ ] 시료 10건 + 주문 50건 생성 5초 이내 완료 (PRD 2.1 성능 기준)
- [ ] `--reset` 실행 시 초기화 3초 이내 완료 (PRD 6.1 초기화 성능 기준)
- [ ] 외래키 정합성 오류(sampleId 미참조 주문) 0건 (PRD 2.2 KPI 기준)

---

## 의존성 맵

```
SCAFFOLD-01 ──► SCAFFOLD-02 ──► SHARED-01 (Sample)
                │               SHARED-02 (Order)
                │               SHARED-03 (OrderStatus)
                │               SHARED-04 (Exceptions)
                │
                ├──► SCAFFOLD-03 (application.properties)
                └──► SCAFFOLD-04 (data/ 디렉토리)

SHARED-01 ──► SHARED-05 (SampleRepository 인터페이스)
              │         └──► SHARED-08 (JsonSampleRepository) ──► TEST-RED-03
              │
SHARED-02 ──► SHARED-06 (OrderRepository 인터페이스)
              │         └──► SHARED-09 (JsonOrderRepository)  ──► TEST-RED-04
              │
SHARED-03 ──► TEST-RED-02 ──► FEATURE-02 (OrderGenerator GREEN)
SHARED-01 ──► TEST-RED-01 ──► FEATURE-01 (SampleGenerator GREEN)

TEST-RED-05 ──► FEATURE-03 (DummyDataService GREEN)
    (FEATURE-03은 FEATURE-01, FEATURE-02 GREEN 완료 후 착수)
                              └──► FEATURE-04 (reset 확인 프롬프트)
                              └──► FEATURE-05 (Application CLI)
                                        └──► FEATURE-06 (결과 요약 출력)
                                        └──► TEST-REVIEW-01~05 (최종 검증)
```

**Critical Path**:
`SCAFFOLD-01 → SCAFFOLD-02 → SHARED-01,03 → TEST-RED-01,02 → FEATURE-01,02 → TEST-RED-05 → FEATURE-03 → FEATURE-05 → TEST-REVIEW-05`

---

## 리스크 대응 계획

| 리스크 | 심각도 | 영향 | 대응 태스크 | 배치 주차 |
|--------|--------|------|------------|-----------|
| JSON 파일 쓰기 중 프로세스 종료 → 파일 손상 | 🔴 높음 | 데이터 손실 | Write-then-Rename 원자적 쓰기 패턴 (SHARED-08, 09) | W1 |
| 두 파일(samples/orders) 동기화 실패 | 🔴 높음 | 외래키 정합성 위반 | reset 처리 순서 고정: orders 먼저 삭제 (FEATURE-03, 04) | W2 |
| 주문 상태 분포 치우침 | 🟡 중간 | 테스트 신뢰성 저하 | `weightedRandom()` 단위 테스트, 100건 생성 시 분포 오차 ±5% 검증 (TEST-RED-02) | W1 |
| 성능 기준 미달 (5초 초과) | 🟡 중간 | PoC 성공 기준 미달 | `saveAll()` 일괄 쓰기 사용 (단건 save 반복 금지), 성능 테스트 (TEST-REVIEW-03) | W2 |
| sampleId 중복 생성 | 🟢 낮음 | 데이터 정합성 오류 | sequence 기반 순번 부여로 원천 차단 (FEATURE-01) | W2 |

---

## 전체 태스크 목록 (Master Backlog)

| ID | 태스크 | 레이어 | 일수 | 주차 | 구현 가이드 |
|----|--------|--------|------|------|------------|
| SCAFFOLD-01 | 프로젝트 초기화 및 build.gradle 설정 | 환경설정 | 0.5 | W1 | spring-boot-starter, jackson, junit5, mockito, jacoco 플러그인 |
| SCAFFOLD-02 | 패키지 디렉토리 구조 생성 | 환경설정 | 0.5 | W1 | com.ssemi.dummygenerator 하위 7개 패키지 |
| SCAFFOLD-03 | application.properties 작성 | 환경설정 | 0.5 | W1 | storage.path.*, generator.default.* |
| SCAFFOLD-04 | data/ 디렉토리 및 초기 JSON 파일 생성 | 환경설정 | 0.5 | W1 | samples.json, orders.json → `[]` |
| SHARED-01 | Sample.java 모델 구현 | SHARED | 0.5 | W1 | 5개 필드, Jackson 어노테이션 |
| SHARED-02 | Order.java 모델 구현 | SHARED | 0.5 | W1 | 5개 필드, OrderStatus 참조 |
| SHARED-03 | OrderStatus.java enum 구현 | SHARED | 0.5 | W1 | 가중치 + weightedRandom() |
| SHARED-04 | 예외 클래스 3종 구현 | SHARED | 0.5 | W1 | DataGenerationException, RepositoryException, FileStorageException |
| SHARED-05 | SampleRepository 인터페이스 정의 | SHARED | 0.5 | W1 | 5개 메서드 계약 |
| SHARED-06 | OrderRepository 인터페이스 정의 | SHARED | 0.5 | W1 | 5개 메서드 계약 |
| SHARED-07 | JacksonConfig.java 구현 | SHARED | 0.5 | W1 | ObjectMapper Bean, 날짜 포맷 설정 |
| SHARED-08 | JsonSampleRepository.java 구현 | SHARED | 1.0 | W1 | Write-then-Rename, ATOMIC_MOVE |
| SHARED-09 | JsonOrderRepository.java 구현 | SHARED | 1.0 | W1 | 동일 원자적 쓰기 패턴 |
| SHARED-10 | GeneratorConfig.java 구현 | SHARED | 0.5 | W1 | 불변 VO, defaults() 팩토리 |
| SHARED-11 | GenerationResult.java 구현 | SHARED | 0.5 | W1 | 불변 VO, 4개 필드 |
| TEST-RED-01 | SampleGeneratorTest.java 작성 (RED) | TEST | 0.5 | W1 | ID 포맷, 범위, 중복 없음 검증 |
| TEST-RED-02 | OrderGeneratorTest.java 작성 (RED) | TEST | 0.5 | W1 | 상태 분포 ±5%, FK 유효성 검증 |
| TEST-RED-03 | JsonSampleRepositoryTest.java 작성 (RED) | TEST | 0.5 | W1 | 임시 디렉토리 격리, CRUD 검증 |
| TEST-RED-04 | JsonOrderRepositoryTest.java 작성 (RED) | TEST | 0.5 | W1 | CRUD, findBySampleId 검증 |
| TEST-RED-05 | DummyDataServiceTest.java 작성 (RED) | TEST | 1.0 | W1 | Mock 기반 흐름 순서 검증 |
| FEATURE-01 | SampleGenerator.java 구현 (GREEN) | FEATURE | 1.0 | W2 | S-001 형식(3자리 제로패딩) ID, 시료명 목록, 범위 내 랜덤 |
| FEATURE-02 | OrderGenerator.java 구현 (GREEN) | FEATURE | 1.0 | W2 | ORD-YYYYMMDD-NNNN, 가중치 상태, 고객사 목록 |
| FEATURE-03 | DummyDataService.java 구현 (GREEN) | FEATURE | 1.0 | W2 | execute() 흐름, resetAll() |
| FEATURE-04 | reset 확인 프롬프트 구현 | FEATURE | 0.5 | W2 | Y/N 입력, N 시 중단 |
| FEATURE-05 | Application.java 구현 (CommandLineRunner) | FEATURE | 1.0 | W2 | parseArgs(), run(), System.exit() |
| FEATURE-06 | 생성 결과 요약 출력 구현 | FEATURE | 0.5 | W2 | 총 건수, 상태별 건수, 실행 시간 |
| TEST-REVIEW-01 | JaCoCo 커버리지 측정 및 누락 케이스 보완 | TEST | 0.5 | W2 | 미커버 브랜치 엣지 케이스 추가 |
| TEST-REVIEW-02 | Application 통합 테스트 작성 | TEST | 0.5 | W2 | @SpringBootTest, JSON 파일 검증 |
| TEST-REVIEW-03 | 성능 검증 (생성 5초, 초기화 3초 기준) | TEST | 0.5 | W2 | --samples 10 --orders 50 실행 시간 측정 + --reset 초기화 시간 측정 |
| TEST-REVIEW-04 | 코드 리팩터링 (SRP 준수 점검) | FEATURE | 0.5 | W2 | 책임 혼재 제거 |
| TEST-REVIEW-05 | JaCoCo 커버리지 100% 최종 확인 | TEST | 0.5 | W2 | 라인/브랜치 커버리지 100% |

**총 일수**: 19.5일 → 1인 개발 버퍼 20% 적용 시 실효 약 2주 (W1: 4일, W2: 4일)

---

## 용어 정의

| 용어 | 설명 |
|------|------|
| SCAFFOLD | 프로젝트 초기화, 디렉토리 구조, 환경 설정 — 모든 개발의 토대 |
| SHARED | 재사용 모델·인터페이스·공통 유틸 — FEATURE 착수 전 완료 필수 |
| RED | TDD RED 단계 — 구현 없이 실패 테스트만 작성 |
| GREEN | TDD GREEN 단계 — 테스트 통과를 위한 최소 구현 |
| REVIEW | TDD REVIEW 단계 — 리팩터링, 코드 품질 개선, 커버리지 검증 |
| Write-then-Rename | 임시 파일 기록 후 ATOMIC_MOVE로 이동하는 파일 단위 원자적 쓰기 패턴 |
| 논리적 FK | RDB 외래키 없이 sampleId 값으로 참조 관계를 유지하는 방식 |

---

*변경 이력*

| 버전 | 날짜 | 변경 내용 | 작성자 |
|------|------|---------|-------|
| 1.0.0 | 2026-06-12 | 최초 작성 (PRD v1.0.0 기반) | Claude |
| 1.0.1 | 2026-06-12 | PRD 정합성 검증 반영: sampleId 포맷 명확화(S-NNN→S-001 3자리 제로패딩), 저장소 충돌 검토 필요 마킹, 2주차 단계 번호 수정(3→4/5), 의존성 맵 화살표 방향 수정, DoD에 초기화 3초·외래키 0건 KPI 추가 | Claude |
