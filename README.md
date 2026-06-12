# DummyDataGenerator

SampleOrderSystem 테스트 환경 구성을 위한 CLI 기반 더미 데이터 자동 생성 도구.
시료(Sample)와 주문(Order) 데이터를 JSON 파일 저장소에 자동으로 생성·삽입한다.

---

## 빠른 시작

```bash
# 기본 실행 (시료 10건 + 주문 50건)
./gradlew bootRun

# 건수 지정
./gradlew bootRun --args="--samples 5 --orders 20"

# 기존 데이터 초기화 후 재생성
./gradlew bootRun --args="--samples 5 --orders 20 --reset"
```

실행 결과는 `data/samples.json`, `data/orders.json` 파일에 저장된다.

---

## CLI 인자

| 인자 | 기본값 | 설명 |
|------|--------|------|
| `--samples N` | 10 | 생성할 시료 건수 |
| `--orders M` | 50 | 생성할 주문 건수 |
| `--reset` | false | 실행 전 기존 데이터 전체 초기화 (Y/N 확인 프롬프트) |

---

## 생성 데이터 명세

### 시료 (Sample)

| 필드 | 형식/범위 |
|------|----------|
| `sampleId` | `S-001`, `S-002`, … (순번 3자리 제로패딩) |
| `name` | 반도체 시료명 10종 중 랜덤 |
| `avgProdTime` | 0.1 ~ 1.0 |
| `yield` | 0.70 ~ 0.99 |
| `stock` | 0 ~ 1000 |

### 주문 (Order)

| 필드 | 형식/범위 |
|------|----------|
| `orderId` | `ORD-YYYYMMDD-NNNN` |
| `sampleId` | 생성된 시료 ID 중 랜덤 참조 |
| `customerName` | 가상 고객사 9종 중 랜덤 |
| `quantity` | 10 ~ 500 |
| `status` | 가중치 분포 (RELEASE 50%, CONFIRMED 25%, RESERVED 10%, PRODUCING 10%, REJECTED 5%) |

---

## 빌드 및 테스트

```bash
# 전체 빌드
./gradlew build

# 테스트 실행 + JaCoCo 커버리지 리포트
./gradlew test

# 커버리지 리포트 열기
open build/reports/jacoco/test/html/index.html
```

**커버리지 목표: 100%** — `./gradlew jacocoTestCoverageVerification`으로 강제 검증.

---

## 아키텍처

```
Application (CommandLineRunner)
    │  CLI 인자 파싱 + Y/N 확인 프롬프트
    ▼
DummyDataService
    ├── SampleGenerator  → SampleRepository (JsonSampleRepository)
    └── OrderGenerator   → OrderRepository  (JsonOrderRepository)
                                │
                         data/samples.json
                         data/orders.json
```

**설계 원칙:**
- Generator는 생성만 담당 (저장소 접근 금지)
- Service만 실행 흐름 제어 (reset → sample 저장 → order 저장)
- Repository는 인터페이스로 분리 — JSON 구현체 교체 가능
- JSON 저장: Write-then-Rename 원자적 쓰기 (파일 손상 방지)
- reset 삭제 순서 고정: `orders` 먼저 삭제 → `samples` 삭제 (논리적 FK 무결성)

---

## 성능 기준

| 항목 | 기준 |
|------|------|
| 시료 10건 + 주문 50건 생성 | 5초 이내 |
| 전체 초기화 (`--reset`) | 3초 이내 |

---

## 기술 스택

- Java 17 / Spring Boot 3.2.5
- Jackson (JSON 직렬화)
- JUnit 5 + Mockito + AssertJ
- JaCoCo (커버리지)
- Gradle 8.x
