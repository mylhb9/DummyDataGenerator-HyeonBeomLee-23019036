# PRD — DummyDataGenerator (Dummy 데이터 생성 Tool PoC)

> **프로젝트명:** DummyDataGenerator  
> **분류:** PoC #4 — Dummy 데이터 생성 Tool  
> **버전:** 1.0.0  
> **작성일:** 2026-06-12  
> **상위 PRD:** `../docs/PRD.md` (전체 총괄)

---

## 목차

1. [배경 및 목적](#1-배경-및-목적)
2. [목표 및 성공 지표](#2-목표-및-성공-지표)
3. [기능 요구사항](#3-기능-요구사항)
4. [생성 데이터 명세](#4-생성-데이터-명세)
5. [아키텍처 설계](#5-아키텍처-설계)
6. [비기능 요구사항](#6-비기능-요구사항)
7. [개발 주안점 (절대 준수 사항)](#7-개발-주안점-절대-준수-사항)
8. [완료 기준 (Definition of Done)](#8-완료-기준-definition-of-done)
9. [용어 정의](#9-용어-정의)

---

## 1. 배경 및 목적

### 1.1 PoC 목적

SampleOrderSystem 개발 및 테스트 시, 실제 데이터 없이도 **다양한 시나리오를 빠르게 검증**할 수 있도록 Test용 Dummy Data를 생성하여 연결된 DB(또는 저장소)에 자동으로 추가하는 도구를 구현한다.

### 1.2 핵심 검증 항목

> "정해진 데이터 명세에 따라 Dummy Data가 자동 생성되고, DataPersistence PoC의 저장소에 정상적으로 저장되는가?"

### 1.3 In-Scope / Out-of-Scope

**In-Scope:**
- 시료(Sample) Dummy Data 생성 및 저장소 삽입
- 주문(Order) Dummy Data 생성 및 저장소 삽입 (다양한 상태 포함)
- 생산 큐(ProductionQueue) Dummy Data 생성
- 생성 건수 지정 가능 (CLI 인자 또는 설정값)
- 기존 데이터 초기화 후 재생성 옵션

**Out-of-Scope:**
- 실제 시스템 비즈니스 로직 수행 — 단순 데이터 삽입만 수행
- 랜덤 이상 데이터(엣지 케이스) 생성 — 정상 데이터 범위 내 생성
- UI 제공 — CLI 실행 방식

---

## 2. 목표 및 성공 지표

### 2.1 성공 기준

| 항목 | 기준 |
|------|------|
| 데이터 삽입 성공률 | 생성 요청 건수의 100% 저장소 삽입 성공 |
| 데이터 다양성 | 모든 주문 상태(RESERVED/CONFIRMED/PRODUCING/RELEASE/REJECTED) 포함 |
| 실행 시간 | 시료 10건 + 주문 50건 생성 기준 **5초 이내** |
| 기존 데이터 보호 | 초기화 옵션 없이 실행 시 기존 데이터 미삭제 |

### 2.2 KPI

- Dummy Data 삽입 성공률: **100%**
- 데이터 정합성 오류 (외래키 위반 등): **0건**
- 단위 테스트 통과율: **100%**

---

## 3. 기능 요구사항

### 3.1 Must Have

#### 3.1.1 시료 Dummy Data 생성

```
As a 개발자,
I want to 시스템에 등록된 것과 같은 형태의 시료 Dummy Data를 생성하고,
So that 실제 시나리오와 유사한 환경에서 테스트할 수 있다.

Acceptance Criteria:
  - [ ] 지정된 건수만큼 Sample 데이터 자동 생성
  - [ ] sampleId: S-001, S-002, ... 형식으로 순번 부여
  - [ ] name: 실제 반도체 시료명과 유사한 형태로 생성
  - [ ] avgProdTime: 0.1 ~ 1.0 min/ea 범위 내 값
  - [ ] yield: 0.70 ~ 0.99 범위 내 값
  - [ ] stock: 0 ~ 1000 ea 범위 내 정수
  - [ ] 중복 sampleId 방지
```

#### 3.1.2 주문 Dummy Data 생성

```
As a 개발자,
I want to 다양한 상태의 주문 Dummy Data를 생성하고,
So that 모니터링 및 상태 전이 테스트가 가능하다.

Acceptance Criteria:
  - [ ] 지정된 건수만큼 Order 데이터 자동 생성
  - [ ] orderId: ORD-YYYYMMDD-NNNN 형식으로 자동 부여
  - [ ] 모든 주문 상태(RESERVED/CONFIRMED/PRODUCING/RELEASE/REJECTED) 고르게 분포
  - [ ] 기존 등록된 sampleId를 참조하여 생성 (외래키 정합성 유지)
  - [ ] customerName: 가상의 고객사명 목록에서 선택
  - [ ] quantity: 10 ~ 500 ea 범위 내 정수
```

#### 3.1.3 저장소 자동 삽입

```
As a 개발자,
I want to 생성된 Dummy Data가 DataPersistence PoC의 저장소에 자동으로 저장되고,
So that 별도의 수동 작업 없이 테스트 환경을 즉시 구성할 수 있다.

Acceptance Criteria:
  - [ ] DataPersistence PoC의 Repository 인터페이스 재사용
  - [ ] 생성 완료 후 저장된 건수 출력
  - [ ] 저장 실패 시 오류 메시지 출력 및 롤백 (DB 사용 시)
```

#### 3.1.4 데이터 초기화 옵션

```
As a 개발자,
I want to 기존 Dummy Data를 모두 삭제하고 새로 생성하는 옵션을 사용하고,
So that 깨끗한 테스트 환경을 빠르게 구성할 수 있다.

Acceptance Criteria:
  - [ ] --reset 또는 설정값으로 초기화 옵션 제공
  - [ ] 초기화 실행 전 확인 메시지 표시 (Y/N)
  - [ ] 초기화 시 모든 주문 → 시료 순서로 삭제 (외래키 제약 준수)
```

### 3.2 Should Have

- 생성 건수를 CLI 인자로 지정 가능 (`--samples 10 --orders 50`)
- 생성 결과 요약 출력 (총 생성 건수, 상태별 주문 건수)

### 3.3 Won't Have (이번 버전 제외)

- CSV 파일 가져오기를 통한 Dummy Data 등록 — 이유: CLI 생성 방식으로 충분
- 이상 데이터 (음수 재고, 잘못된 상태 등) 의도적 생성 — 이유: 정합성 유지 우선

---

## 4. 생성 데이터 명세

### 4.1 시료 샘플 목록 (고정값 활용 가능)

| sampleId | name | avgProdTime | yield | stock 범위 |
|---------|------|------------|-------|-----------|
| S-001 | 실리콘 웨이퍼-8인치 | 0.5 | 0.92 | 0 ~ 1000 |
| S-002 | GaN 에피택셀-4인치 | 0.3 | 0.78 | 0 ~ 500 |
| S-003 | SiC 파워기판-6인치 | 0.8 | 0.92 | 0 ~ 300 |
| S-004 | 포토레지스트-PR7 | 0.2 | 0.95 | 0 ~ 1500 |
| S-005 | 산화막 웨이퍼-SiO2 | 0.6 | 0.88 | 0 ~ 800 |

### 4.2 가상 고객사 목록

```java
List<String> CUSTOMERS = List.of(
    "LG이노텍", "SK하이닉스", "삼성전자 파운드리",
    "DB하이텍", "동운아나텍", "텔레칩스",
    "네패스", "하나마이크론", "SFA반도체"
);
```

### 4.3 주문 상태 분포 기준

| 상태 | 비율 |
|------|-----|
| RESERVED | 10% |
| CONFIRMED | 25% |
| PRODUCING | 10% |
| RELEASE | 50% |
| REJECTED | 5% |

---

## 5. 아키텍처 설계

### 5.1 패키지 구조

```
com.ssemi.dummygenerator
├── model
│   ├── Sample.java
│   └── Order.java
├── repository
│   └── (DataPersistence PoC의 Repository 인터페이스 재사용)
├── generator
│   ├── SampleGenerator.java     # 시료 Dummy Data 생성
│   ├── OrderGenerator.java      # 주문 Dummy Data 생성
│   └── GeneratorConfig.java     # 생성 건수, 옵션 설정
├── service
│   └── DummyDataService.java    # 생성 → 저장 흐름 제어
└── Application.java             # CLI 인자 파싱 및 실행 진입점
```

### 5.2 실행 흐름

```
1. CLI 인자 파싱 (건수, 초기화 옵션)
2. --reset 옵션 시: 기존 데이터 전체 삭제 (주문 → 시료 순)
3. SampleGenerator: 시료 Dummy Data N건 생성 → 저장소 삽입
4. OrderGenerator: 기존 sampleId 조회 → 주문 Dummy Data M건 생성 → 저장소 삽입
5. 결과 요약 출력
```

---

## 6. 비기능 요구사항

### 6.1 성능

- 시료 10건 + 주문 50건 생성 및 삽입: **5초 이내**
- 초기화(전체 삭제): **3초 이내**

### 6.2 안전성

- 초기화 전 반드시 확인 프롬프트 표시
- 생성 중 오류 발생 시 부분 저장 방지 (트랜잭션 사용)
- 외래키 제약 위반 방지 (시료 먼저 생성 후 주문 생성)

### 6.3 재사용성

- DataPersistence PoC의 Repository 인터페이스를 그대로 재사용
- SampleOrderSystem으로 코드 이식 용이

---

## 7. 개발 주안점 (절대 준수 사항)

| # | 주안점 | 적용 방법 |
|---|-------|---------|
| 1 | **문서 관리** | 생성 데이터 명세(섹션 4)를 구현 전 완성하고 변경 시 즉시 업데이트 |
| 2 | **Harness 도입** | SampleGenerator, OrderGenerator 단위 테스트를 구현 전 먼저 작성 |
| 3 | **Test** | 생성 건수 정확성, 상태 분포 비율, 저장 성공 여부 단위 테스트 필수 |
| 4 | **CleanCode** | Generator 클래스 단일 책임 (생성만), Service에서 흐름 제어 분리 |
| 5 | **Commit 이력** | Generator 구현, 저장소 연동, CLI 파싱을 분리 커밋 |

---

## 8. 완료 기준 (Definition of Done)

- [ ] 시료 Dummy Data N건 생성 및 저장소 삽입 정상 동작
- [ ] 주문 Dummy Data M건 생성 (모든 상태 포함) 및 저장소 삽입 정상 동작
- [ ] 초기화 옵션(--reset) 정상 동작 확인
- [ ] 생성 결과 요약(총 건수, 상태별 건수) 출력
- [ ] SampleGenerator, OrderGenerator 단위 테스트 통과

---

## 9. 용어 정의

| 용어 | 설명 |
|------|------|
| Dummy Data | 실제 업무 데이터가 아닌 테스트 목적으로 생성된 가상 데이터 |
| Generator | 정해진 규칙에 따라 Dummy Data를 생성하는 컴포넌트 |
| 초기화 (Reset) | 기존의 모든 Dummy Data를 삭제하고 새로 생성하는 작업 |
| CLI 인자 | Command Line Interface에서 실행 시 전달하는 파라미터 |

---

*변경 이력*

| 버전 | 날짜 | 변경 내용 | 작성자 |
|-----|------|---------|-------|
| 1.0.0 | 2026-06-12 | 최초 작성 | - |
