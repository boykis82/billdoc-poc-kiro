# 구현 계획: 청구서 발행 시스템 (billdoc-issuance)

## 개요

Legacy 고정 컬럼 기반 청구서 시스템을 JSON 기반 modular monolithic 구조로 재구축한다. billdoc-api에 인터페이스/DTO를 정의하고, billdoc-impl에 비즈니스 로직을 구현한다. TDD 사이클을 따르며, jqwik 기반 Property-Based Testing으로 정확성 속성을 검증한다.

## Tasks

- [x] 1. 프로젝트 구조 및 빌드 설정
  - [x] 1.1 Gradle 멀티모듈 프로젝트 구성
    - 루트 `settings.gradle`에 `billdoc-api`, `billdoc-impl` 서브모듈 등록
    - 루트 `build.gradle`에 공통 의존성 설정 (Java 25, Spring Boot 4.x, Lombok)
    - `billdoc-api/build.gradle`: Jackson 의존성
    - `billdoc-impl/build.gradle`: billdoc-api 의존, Spring Boot Starter, MyBatis, Oracle JDBC, jqwik, JUnit 5, AssertJ, Mockito 의존성
    - _Requirements: 12.1, 12.2, 12.3_

- [x] 2. billdoc-api 모듈: DTO 및 Enum 정의
  - [x] 2.1 BillTypeCode, ContractType enum 생성
    - `com.billing.billdoc.api.dto.BillTypeCode`: WIRELESS, INTEGRATED, MVNO
    - `com.billing.billdoc.api.dto.ContractType`: WIRELESS, WIRED, NON_LINE, MVNO
    - _Requirements: 2.1, 2.2, 2.3_
  - [x] 2.2 Contract, BillDocRequest, BillDocResponse DTO 생성
    - `Contract`: type(ContractType) 필드 포함
    - `BillDocRequest`: billYm, billAccountId, tenantId, reissue, contracts 필드 (TMF678 호환)
    - `BillDocResponse`: id, href, billNo, billingAccountId, billDate, billType, state, amountDue, sectors 필드 (TMF678 호환)
    - _Requirements: 6.1, 11.1, 11.2_
  - [x] 2.3 SectorData DTO 생성
    - sectorId, tenantId, billType 공통 필드 + `Map<String, Object> content` 동적 콘텐츠 영역
    - 타입 안전 접근 헬퍼 메서드 `<T> T get(String key, Class<T> type)` 구현
    - _Requirements: 4.4, 10.1, 10.2, 10.3_
  - [x] 2.4 ProcessedSector, BillDocument, BillDocContext, SectorError 도메인 모델 생성
    - `ProcessedSector`: sectorId, sectorName, displayOrder, content
    - `BillDocument`: billType, sectors, errors
    - `BillDocContext`: accountId, tenantId, billType, reissue, layoutMetaMap
    - `SectorError`: sectorId, message
    - _Requirements: 3.1, 8.4_

- [x] 3. billdoc-api 모듈: 서비스 인터페이스 및 SPI 정의
  - [x] 3.1 BillDocService 인터페이스 생성
    - `generateBillDoc(BillDocRequest)`: 단건 청구서 발행 (재발행용)
    - `generateBillDocs(List<BillDocRequest>)`: 다건 청구서 발행 (배치용)
    - _Requirements: 6.1_
  - [x] 3.2 SectorProcessor SPI 인터페이스 생성
    - `getSectorId()`: 처리 대상 sector_id 반환
    - `process(SectorData, BillDocContext)`: 섹터 데이터 처리
    - `default int getOrder()`: 프로세서 우선순위
    - _Requirements: 3.4, 6.3, 8.2, 8.4_

- [x] 4. Checkpoint - billdoc-api 모듈 검증
  - billdoc-api 모듈 컴파일 확인, 모든 인터페이스와 DTO가 올바르게 정의되었는지 확인. 사용자에게 질문이 있으면 문의.

- [x] 5. billdoc-impl: JSON 파서 및 직렬화기 구현
  - [x] 5.1 SectorJsonParser 구현
    - Jackson ObjectMapper를 주입받아 JSON 문자열을 `Map<String, Object>`로 파싱
    - 유효하지 않은 JSON 시 `SectorParseException` 발생 (sector_id, 청구계정ID 포함)
    - _Requirements: 5.1, 5.2_
  - [x] 5.2 SectorJsonSerializer 구현
    - `Map<String, Object>`를 JSON 문자열로 직렬화
    - 직렬화 실패 시 `SectorSerializeException` 발생
    - _Requirements: 5.3_
  - [x] 5.3 SectorParseException, SectorSerializeException 예외 클래스 생성
    - _Requirements: 5.2_
  - [x] 5.4 Property 3 속성 테스트: JSON 파싱/직렬화 라운드트립
    - **Property 3: JSON 파싱/직렬화 라운드트립**
    - 임의의 유효한 Map<String, Object>에 대해 serialize → parse 라운드트립 검증
    - jqwik `@Property(tries = 100)` + 커스텀 `@Provide` 생성기
    - **Validates: Requirements 5.1, 5.3, 5.4**
  - [x] 5.5 Property 4 속성 테스트: 유효하지 않은 JSON 파싱 시 오류 메시지 포함
    - **Property 4: 유효하지 않은 JSON 파싱 시 오류 메시지 포함**
    - 임의의 유효하지 않은 문자열에 대해 파싱 예외 메시지에 sector_id, 청구계정ID 포함 검증
    - **Validates: Requirements 5.2**
  - [x] 5.6 Property 5 속성 테스트: 동적 콘텐츠 영역의 필드 유연성
    - **Property 5: 동적 콘텐츠 영역의 필드 유연성**
    - 임의의 키-값 쌍 집합에 대해 파싱 후 모든 키 접근 가능, 새 키 추가 시 기존 키 영향 없음 검증
    - **Validates: Requirements 4.3, 4.4, 10.2, 10.3**

- [x] 6. billdoc-impl: 청구서 유형 결정기 구현
  - [x] 6.1 BillTypeResolver 구현
    - 계약 목록 분석: 무선만 → WIRELESS, MVNO만 → MVNO, 혼합 → INTEGRATED
    - 결정 불가 시 `BillTypeResolveException` 발생
    - _Requirements: 2.1, 2.2, 2.3, 2.4_
  - [x] 6.2 Property 1 속성 테스트: 청구서 유형 결정의 완전성
    - **Property 1: 청구서 유형 결정의 완전성**
    - 임의의 비어있지 않은 계약 목록에 대해 유형 결정 규칙 검증
    - wirelessOnly → WIRELESS, mvnoOnly → MVNO, mixed → INTEGRATED
    - **Validates: Requirements 2.1, 2.2, 2.3**
  - [x] 6.3 BillTypeResolver 단위 테스트
    - 빈 계약 목록 시 예외 발생, 유선만 존재하는 경우 등 경계 케이스
    - _Requirements: 2.1, 2.2, 2.3_

- [x] 7. billdoc-impl: 기준정보 인메모리 캐시 구현
  - [x] 7.1 ReferenceDataCache 구현
    - `ConcurrentHashMap` 기반 인메모리 캐시
    - `loadAll()`: 배치 시작 시 모든 기준정보 일괄 적재
    - `getReferenceData(category, code)`: 캐시 조회, 미스 시 DB 단건 조회 후 적재
    - `clear()`: 캐시 초기화
    - 별도 캐시 무효화 정책 없음
    - _Requirements: 7.1, 7.2, 7.3, 7.4_
  - [x] 7.2 Property 9 속성 테스트: 기준정보 캐시 적재/조회 일관성
    - **Property 9: 기준정보 캐시 적재/조회 일관성**
    - 임의의 (category, code, name) 데이터 집합에 대해 loadAll 후 조회 일관성 검증
    - **Validates: Requirements 7.1, 7.2, 7.3**
  - [x] 7.3 ReferenceDataCache 단위 테스트
    - loadAll 후 clear 동작, 캐시 미스 시 DB 조회 동작 검증
    - _Requirements: 7.1, 7.2, 7.3_

- [x] 8. Checkpoint - 핵심 컴포넌트 검증
  - JSON 파서/직렬화기, 유형 결정기, 캐시 컴포넌트의 테스트 통과 확인. 사용자에게 질문이 있으면 문의.

- [x] 9. billdoc-impl: 섹터 프로세서 구현
  - [x] 9.1 AbstractSectorProcessor 추상 클래스 구현
    - 공통 섹터 처리 로직 (기준정보 조회, 레이아웃 메타 적용 등) 템플릿 메서드 패턴
    - _Requirements: 8.4_
  - [x] 9.2 DefaultSectorProcessor 구현
    - 등록되지 않은 sector_id를 동적으로 처리하는 기본 프로세서
    - `Map<String, Object>` 기반 동적 바인딩으로 JSON 스키마 변경에 유연 대응
    - _Requirements: 4.3, 4.4, 10.2_
  - [x] 9.3 SummarySectorWrapper 타입 래퍼 클래스 구현
    - S001 요약 섹터 전용 타입 안전 접근 래퍼
    - getAccountId(), getContractCount(), getBilledAmount(), getUnpaidAmount() 등
    - _Requirements: 10.4_
  - [x] 9.4 UnpaidSectorProcessor (재발행 전용) 구현
    - `@ConditionalOnProperty(name = "billdoc.mode", havingValue = "reissue")`
    - S003 섹터에 대해 실시간 미납 정보 조회로 현행화
    - _Requirements: 6.2, 6.3_
  - [x] 9.5 Property 6 속성 테스트: 타입 래퍼 클래스의 정확성
    - **Property 6: 타입 래퍼 클래스의 정확성**
    - 임의의 Map 데이터에 대해 래퍼 getter 반환값과 Map 직접 조회값 동일 검증
    - **Validates: Requirements 10.4**
  - [x] 9.6 Property 8 속성 테스트: 재발행 모드에서의 프로세서 교체
    - **Property 8: 재발행 모드에서의 프로세서 교체**
    - 임의의 sector_id + 재발행 모드 조합에 대해 올바른 프로세서 선택 검증
    - **Validates: Requirements 6.2**

- [x] 10. billdoc-impl: 청구서 조립기 구현
  - [x] 10.1 BillDocAssembler 구현
    - `Map<String, SectorProcessor> processorMap`을 외부 주입받아 순회
    - 미등록 sector_id는 DefaultSectorProcessor로 폴백
    - 개별 섹터 처리 실패 시 스킵 후 나머지 계속 처리 (SectorError 수집)
    - _Requirements: 8.1, 8.2, 8.3, 8.4_
  - [x] 10.2 Property 7 속성 테스트: 조립기의 프로세서 순회 완전성
    - **Property 7: 조립기의 프로세서 순회 완전성**
    - 임의의 프로세서 목록 + 섹터 데이터 목록에 대해 결과 섹터 수 == 입력 섹터 수 검증
    - **Validates: Requirements 8.1, 8.2**
  - [x] 10.3 BillDocAssembler 단위 테스트
    - 프로세서 미등록 섹터의 기본 처리, 섹터 처리 실패 시 스킵 동작 검증
    - _Requirements: 8.1, 8.3_

- [x] 11. Checkpoint - 섹터 프로세서 및 조립기 검증
  - 모든 섹터 프로세서와 조립기의 테스트 통과 확인. 사용자에게 질문이 있으면 문의.

- [x] 12. billdoc-impl: MyBatis 매퍼 및 DB 연동
  - [x] 12.1 SectorDataMapper 인터페이스 및 XML 매퍼 생성
    - `selectByAccountIds`: chunk 단위 IN 조건 일괄 조회 (배치용)
    - `selectByAccountId`: 단건 청구계정 조회 (재발행용)
    - _Requirements: 9.2_
  - [x] 12.2 BillTargetMapper 인터페이스 및 XML 매퍼 생성
    - `selectBillTargets`: 청구 대상 청구계정 목록 페이징 조회
    - _Requirements: 9.1_
  - [x] 12.3 SectorLayoutMapper 인터페이스 및 XML 매퍼 생성
    - `selectLayouts`: 테넌트 + 청구서유형별 섹터 레이아웃 메타 조회
    - _Requirements: 1.2, 3.2, 3.3_
  - [x] 12.4 ReferenceDataMapper 인터페이스 및 XML 매퍼 생성
    - `selectAll`: 전체 기준정보 조회 (배치 캐시 적재용)
    - `selectByKey`: 단건 기준정보 조회 (캐시 미스 대응)
    - _Requirements: 7.1, 7.2_
  - [x] 12.5 SectorDataRow, BillTargetRow, SectorLayoutMeta, ReferenceDataRow 매퍼 결과 모델 생성
    - _Requirements: 4.1_

- [x] 13. billdoc-impl: BillDocServiceImpl 서비스 구현체 및 통합 연결
  - [x] 13.1 BillDocServiceImpl 구현
    - `generateBillDoc`: 단건 재발행 흐름 (BillTypeResolver → SectorDataMapper → BillDocAssembler)
    - `generateBillDocs`: 다건 배치 흐름 (chunk 단위 분할 조회 → 조립)
    - chunk 크기 설정값 관리 (`billdoc.chunk-size` 프로퍼티)
    - _Requirements: 6.1, 9.1, 9.2, 9.3_
  - [x] 13.2 Spring 설정 클래스 구현
    - SectorProcessor 빈 등록 및 processorMap 구성
    - ObjectMapper 빈 설정
    - 프로퍼티 설정 (`billdoc.chunk-size`, `billdoc.mode`)
    - _Requirements: 8.2, 6.2_
  - [x] 13.3 Property 10 속성 테스트: chunk 분할 조회의 정확성
    - **Property 10: chunk 분할 조회의 정확성**
    - 임의의 청구계정ID 목록 + chunk 크기에 대해 분할 조회 합산 == 전체 조회 검증
    - **Validates: Requirements 9.2**
  - [x] 13.4 Property 2 속성 테스트: 테넌트-청구서유형별 섹터 레이아웃 독립성
    - **Property 2: 테넌트-청구서유형별 섹터 레이아웃 독립성**
    - 임의의 (tenantId, billType, sectorId) 조합에 대해 레이아웃 독립 적용 검증
    - **Validates: Requirements 1.1, 1.2, 1.3, 2.4, 3.2**
  - [x] 13.5 Property 11 속성 테스트: 섹터 데이터 저장 시 필요 항목만 포함
    - **Property 11: 섹터 데이터 저장 시 필요 항목만 포함**
    - 임의의 레이아웃 메타 + 섹터 데이터에 대해 JSON 키 집합 ⊆ 레이아웃 필드 집합 검증
    - **Validates: Requirements 4.2**

- [x] 14. Checkpoint - 전체 통합 검증
  - 모든 테스트 통과 확인. billdoc-api와 billdoc-impl 간 의존성 방향 검증. 사용자에게 질문이 있으면 문의.

- [x] 15. DB 스키마 및 SQL 스크립트 생성
  - [x] 15.1 DDL 스크립트 생성
    - BILL_SECTOR_DATA, BILL_SECTOR_LAYOUT, BILL_REFERENCE_DATA, BILL_TARGET 테이블 생성 SQL
    - 인덱스 생성 (IDX_BILL_SECTOR_DATA_01 등)
    - JSON CHECK 제약조건 포함
    - _Requirements: 4.1, 3.3_

- [x] 16. 최종 Checkpoint - 전체 시스템 검증
  - 모든 테스트 통과, 빌드 성공 확인. 사용자에게 질문이 있으면 문의.

## Notes

- `*` 표시된 태스크는 선택적이며 빠른 MVP를 위해 건너뛸 수 있습니다
- 각 태스크는 특정 요구사항을 참조하여 추적 가능합니다
- Checkpoint에서 점진적 검증을 수행합니다
- Property 테스트는 jqwik 라이브러리를 사용하여 정확성 속성을 검증합니다
- 단위 테스트는 JUnit 5 + AssertJ + Mockito를 사용합니다
