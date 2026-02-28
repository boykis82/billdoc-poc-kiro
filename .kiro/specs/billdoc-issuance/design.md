# 청구서 발행 시스템 설계 문서

## 개요 (Overview)

본 문서는 유무선 통신 billing system의 청구서 발행 모듈(billdoc)을 재구축하기 위한 상세 설계를 기술한다. Legacy 시스템의 고정 컬럼 기반 섹터 관리 방식을 JSON 기반으로 전환하고, 멀티테넌시를 지원하며, 대용량 정기청구서 배치와 온라인 재발행청구서 모듈이 동일한 API를 공유하는 구조를 설계한다.

### 설계 목표

1. **로직 이원화 방지**: 정기청구서 배치와 재발행청구서 온라인이 동일한 API를 사용하되, 재발행 전용 커스텀이 가능한 구조
2. **JSON 기반 섹터 데이터**: Legacy의 항목1~항목100 고정 컬럼을 JSON 단일 컬럼으로 전환하여 공간 효율성 확보 및 메타 정보 체계화
3. **개방-폐쇄 원칙(OCP)**: 새로운 섹터 추가 시 메인 흐름 코드 변경 없이 섹터_프로세서 등록만으로 확장
4. **정적 타입 + 동적 스키마 공존**: `Map<String, Object>` 기반 동적 바인딩과 선택적 타입 래퍼 클래스를 통한 유연성과 타입 안전성 양립
5. **TMForum TMF678 표준 호환**: 업계 표준과의 호환성 확보

### 기술 스택

| 항목 | 기술 |
|------|------|
| 언어 | Java 25 |
| 프레임워크 | Spring Boot 4.x |
| ORM | MyBatis |
| DBMS | Oracle |
| 빌드 | Gradle 9.2 |
| 유틸리티 | Lombok |
| 아키텍처 | Modular Monolithic |
| 개발 방법론 | TDD |


## 아키텍처 (Architecture)

### 모듈 구조

Modular Monolithic 아키텍처를 채택하며, `billdoc-api`와 `billdoc-impl` 두 개의 서브모듈로 구성한다.

```
billdoc/
├── billdoc-api/          # 공개 API 인터페이스 및 DTO
│   └── src/main/java/
│       └── com/billing/billdoc/api/
│           ├── BillDocService.java              # 청구서 생성 서비스 인터페이스
│           ├── dto/
│           │   ├── BillDocRequest.java           # 청구서 발행 요청 DTO
│           │   ├── BillDocResponse.java          # 청구서 발행 응답 DTO (TMF678 호환)
│           │   ├── SectorData.java               # 섹터 데이터 DTO
│           │   └── BillTypeCode.java             # 청구서 유형 enum
│           └── spi/
│               └── SectorProcessor.java          # 섹터 프로세서 SPI
│
├── billdoc-impl/         # 비즈니스 로직 구현체
│   └── src/main/java/
│       └── com/billing/billdoc/impl/
│           ├── BillDocServiceImpl.java           # 서비스 구현체
│           ├── assembler/
│           │   └── BillDocAssembler.java         # 청구서 조립기
│           ├── processor/
│           │   ├── AbstractSectorProcessor.java  # 공통 섹터 프로세서
│           │   ├── DefaultSectorProcessor.java   # 기본 섹터 프로세서 (동적 처리)
│           │   └── reissue/
│           │       └── UnpaidSectorProcessor.java # 재발행 전용: 미납 섹터 프로세서
│           ├── cache/
│           │   └── ReferenceDataCache.java       # 기준정보 인메모리 캐시
│           ├── resolver/
│           │   └── BillTypeResolver.java         # 청구서 유형 결정기
│           ├── json/
│           │   ├── SectorJsonParser.java         # JSON 파서
│           │   └── SectorJsonSerializer.java     # JSON 직렬화기
│           └── mapper/
│               ├── BillTargetMapper.java         # 청구 대상 조회 MyBatis 매퍼
│               └── SectorDataMapper.java         # 섹터 데이터 조회 MyBatis 매퍼
│
└── build.gradle          # 루트 빌드 스크립트
```

### 의존성 방향

```mermaid
graph LR
    A[billdoc-api] -->|정의| B[인터페이스 & DTO]
    C[billdoc-impl] -->|의존| A
    D[정기청구서 배치 모듈] -->|사용| A
    E[재발행청구서 온라인 모듈] -->|사용| A
    C -->|구현| B
```

- `billdoc-api`: 인터페이스, DTO, SPI 정의. 외부 모듈이 의존하는 유일한 모듈
- `billdoc-impl`: 비즈니스 로직 구현. `billdoc-api`에 의존하되, 역방향 의존 없음
- 정기청구서 배치 모듈, 재발행청구서 온라인 모듈: `billdoc-api`만 의존

### 청구서 발행 흐름

```mermaid
sequenceDiagram
    participant Client as 배치/온라인 모듈
    participant Service as BillDocService
    participant Resolver as BillTypeResolver
    participant Assembler as BillDocAssembler
    participant Cache as ReferenceDataCache
    participant Mapper as SectorDataMapper
    participant Processor as SectorProcessor

    Client->>Service: generateBillDoc(request)
    Service->>Resolver: resolve(contracts)
    Resolver-->>Service: BillTypeCode
    Service->>Mapper: selectSectorDataByAccountIds(accountIds)
    Mapper-->>Service: List<SectorDataRow>
    Service->>Assembler: assemble(billType, sectorDataRows)
    loop 각 섹터별
        Assembler->>Processor: process(sectorData, context)
        Processor->>Cache: getReferenceData(key)
        Cache-->>Processor: 기준정보
        Processor-->>Assembler: ProcessedSector
    end
    Assembler-->>Service: BillDocument
    Service-->>Client: BillDocResponse
```


## 컴포넌트 및 인터페이스 (Components and Interfaces)

### 1. BillDocService (청구서 생성 서비스 인터페이스)

`billdoc-api` 모듈에 정의되는 핵심 서비스 인터페이스. 정기청구서 배치와 재발행청구서 온라인 모듈이 공통으로 사용한다.

```java
package com.billing.billdoc.api;

import java.util.List;

public interface BillDocService {

    /**
     * 단건 청구서 발행 (재발행청구서 온라인용)
     */
    BillDocResponse generateBillDoc(BillDocRequest request);

    /**
     * 다건 청구서 발행 (정기청구서 배치용)
     * chunk 단위로 청구계정ID 목록을 받아 일괄 처리
     */
    List<BillDocResponse> generateBillDocs(List<BillDocRequest> requests);
}
```

### 2. SectorProcessor (섹터 프로세서 SPI)

개별 섹터의 데이터를 처리하는 플러그인 인터페이스. OCP를 실현하는 핵심 확장 지점이다.

```java
package com.billing.billdoc.api.spi;

public interface SectorProcessor {

    /**
     * 이 프로세서가 처리할 수 있는 sector_id를 반환
     */
    String getSectorId();

    /**
     * 섹터 데이터를 처리하여 인쇄용 결과를 생성
     */
    ProcessedSector process(SectorData sectorData, BillDocContext context);

    /**
     * 프로세서 우선순위 (낮을수록 먼저 실행)
     */
    default int getOrder() {
        return 0;
    }
}
```

### 3. BillDocAssembler (청구서 조립기)

섹터_프로세서 목록을 외부에서 주입받아 순회하며 청구서를 조립한다. 메인 흐름 코드는 섹터 추가/변경에 영향받지 않는다.

```java
package com.billing.billdoc.impl.assembler;

@Component
@RequiredArgsConstructor
public class BillDocAssembler {

    private final Map<String, SectorProcessor> processorMap;

    /**
     * 섹터 데이터 목록을 순회하며 각 섹터_프로세서에 위임하여 청구서를 조립한다.
     * 등록되지 않은 sector_id는 DefaultSectorProcessor가 처리한다.
     */
    public BillDocument assemble(BillTypeCode billType,
                                  List<SectorData> sectorDataList,
                                  BillDocContext context) {
        List<ProcessedSector> sectors = sectorDataList.stream()
            .map(sd -> {
                SectorProcessor processor = processorMap.getOrDefault(
                    sd.getSectorId(),
                    processorMap.get("DEFAULT")
                );
                return processor.process(sd, context);
            })
            .toList();

        return BillDocument.builder()
            .billType(billType)
            .sectors(sectors)
            .build();
    }
}
```

### 4. BillTypeResolver (청구서 유형 결정기)

청구계정에 묶인 계약 구성을 분석하여 청구서 유형을 결정한다.

```java
package com.billing.billdoc.impl.resolver;

@Component
public class BillTypeResolver {

    public BillTypeCode resolve(List<Contract> contracts) {
        boolean hasWireless = contracts.stream()
            .anyMatch(c -> c.getType() == ContractType.WIRELESS);
        boolean hasNonWireless = contracts.stream()
            .anyMatch(c -> c.getType() == ContractType.WIRED
                        || c.getType() == ContractType.NON_LINE);
        boolean allMvno = contracts.stream()
            .allMatch(c -> c.getType() == ContractType.MVNO);

        if (allMvno) {
            return BillTypeCode.MVNO;
        }
        if (hasWireless && hasNonWireless) {
            return BillTypeCode.INTEGRATED;
        }
        if (hasWireless) {
            return BillTypeCode.WIRELESS;
        }
        throw new IllegalStateException(
            "청구서 유형을 결정할 수 없는 계약 구성입니다: " + contracts);
    }
}
```

### 5. ReferenceDataCache (기준정보 인메모리 캐시)

```java
package com.billing.billdoc.impl.cache;

@Component
public class ReferenceDataCache {

    private final Map<String, Map<String, String>> cache = new ConcurrentHashMap<>();
    private final ReferenceDataMapper referenceDataMapper;

    /**
     * 정기청구서 배치 시작 시 호출. 모든 기준정보를 일괄 적재한다.
     */
    public void loadAll() {
        List<ReferenceDataRow> rows = referenceDataMapper.selectAll();
        rows.forEach(row ->
            cache.computeIfAbsent(row.getCategory(), k -> new ConcurrentHashMap<>())
                 .put(row.getCode(), row.getName())
        );
    }

    /**
     * 기준정보 조회. 캐시에 없으면 DB에서 단건 조회 후 캐시에 적재한다.
     * (OLTP 재발행 시 캐시 미스 대응)
     */
    public String getReferenceData(String category, String code) {
        return cache.computeIfAbsent(category, k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(code, k ->
                        referenceDataMapper.selectByKey(category, code));
    }

    /**
     * 캐시 초기화
     */
    public void clear() {
        cache.clear();
    }
}
```

### 6. SectorJsonParser / SectorJsonSerializer (JSON 파서 / 직렬화기)

Jackson의 `ObjectMapper`를 활용하여 JSON 문자열과 `Map<String, Object>` 간 변환을 수행한다. `@JsonAnySetter` / `@JsonAnyGetter`를 활용하지 않고, 동적 콘텐츠 영역 자체를 `Map`으로 관리하여 스키마 변경에 유연하게 대응한다.

```java
package com.billing.billdoc.impl.json;

@Component
@RequiredArgsConstructor
public class SectorJsonParser {

    private final ObjectMapper objectMapper;

    /**
     * JSON 문자열을 Map<String, Object>로 파싱한다.
     * @throws SectorParseException 유효하지 않은 JSON인 경우
     */
    public Map<String, Object> parse(String json, String sectorId, String accountId) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new SectorParseException(
                "섹터 데이터 파싱 실패 [sectorId=%s, accountId=%s]: %s"
                    .formatted(sectorId, accountId, e.getMessage()), e);
        }
    }
}

@Component
@RequiredArgsConstructor
public class SectorJsonSerializer {

    private final ObjectMapper objectMapper;

    /**
     * Map<String, Object>를 JSON 문자열로 직렬화한다.
     */
    public String serialize(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw new SectorSerializeException(
                "섹터 데이터 직렬화 실패: " + e.getMessage(), e);
        }
    }
}
```

### 7. 정적 타입 언어에서의 JSON 스키마 유연 대응 전략

Java의 정적 타입 특성에서 JSON 스키마 변경에 유연하게 대응하기 위한 이중 전략을 채택한다.

#### 전략 1: Map 기반 동적 바인딩 (기본)

모든 섹터 데이터의 동적 콘텐츠 영역을 `Map<String, Object>`로 관리한다. JSON 필드가 추가/변경되어도 Java 클래스 변경이 불필요하다.

```java
@Data
@Builder
public class SectorData {
    private String sectorId;
    private String tenantId;
    private BillTypeCode billType;
    private Map<String, Object> content;  // 동적 콘텐츠 영역

    /**
     * 키 기반 접근 헬퍼 메서드
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> type) {
        Object value = content.get(key);
        if (value == null) return null;
        if (type.isInstance(value)) return type.cast(value);
        throw new ClassCastException(
            "섹터[%s] 키[%s]: 기대 타입=%s, 실제 타입=%s"
                .formatted(sectorId, key, type.getSimpleName(),
                           value.getClass().getSimpleName()));
    }
}
```

#### 전략 2: 선택적 타입 래퍼 클래스 (타입 안전성이 필요한 섹터)

비즈니스 로직에서 빈번하게 접근하는 특정 섹터에 대해서는 타입 래퍼 클래스를 선택적으로 제공한다.

```java
/**
 * S001 섹터 전용 타입 래퍼 (요약 정보 섹터)
 * Map<String, Object>를 감싸서 타입 안전한 접근을 제공한다.
 */
public class SummarySectorWrapper {

    private final Map<String, Object> content;

    public SummarySectorWrapper(SectorData sectorData) {
        this.content = sectorData.getContent();
    }

    public String getAccountId() {
        return (String) content.get("accountId");
    }

    public Integer getContractCount() {
        return ((Number) content.getOrDefault("contractCount", 0)).intValue();
    }

    public Long getBilledAmount() {
        return ((Number) content.getOrDefault("billedAmount", 0L)).longValue();
    }

    public Long getUnpaidAmount() {
        return ((Number) content.getOrDefault("unpaidAmount", 0L)).longValue();
    }

    // JSON 스키마에 새 필드가 추가되어도 래퍼에 메서드를 추가하지 않으면
    // Map 기반으로 sectorData.get("newField", String.class)로 접근 가능
}
```

#### 설계 결정 근거

| 접근 방식 | 장점 | 단점 | 적용 시점 |
|-----------|------|------|-----------|
| `Map<String, Object>` | 스키마 변경 시 코드 변경 불필요 | 타입 안전성 없음, IDE 자동완성 불가 | 기본 (모든 섹터) |
| 타입 래퍼 클래스 | 타입 안전, IDE 지원, 비즈니스 의미 명확 | 스키마 변경 시 래퍼 수정 필요 | 선택적 (빈번 접근 섹터) |

이 이중 전략으로 "새 필드 추가 시 기존 소스 변경 없음"이라는 요구사항을 충족하면서도, 핵심 비즈니스 로직에서는 타입 안전성을 확보한다.

### 8. 재발행 전용 커스텀 구조

재발행청구서에서 현행화가 필요한 영역(예: 미납 정보)은 동일한 `SectorProcessor` 인터페이스를 구현하되, Spring Profile 또는 조건부 빈 등록으로 교체한다.

```java
/**
 * 재발행 전용 미납 섹터 프로세서.
 * 정기청구서에서는 DefaultSectorProcessor가 S003을 처리하지만,
 * 재발행 시에는 이 프로세서가 실시간 미납 정보를 조회하여 현행화한다.
 */
@Component
@ConditionalOnProperty(name = "billdoc.mode", havingValue = "reissue")
public class UnpaidSectorProcessor implements SectorProcessor {

    private final UnpaidInfoService unpaidInfoService;

    @Override
    public String getSectorId() {
        return "S003";
    }

    @Override
    public ProcessedSector process(SectorData sectorData, BillDocContext context) {
        // 실시간 미납 정보 조회로 현행화
        UnpaidInfo unpaidInfo = unpaidInfoService.getCurrentUnpaidInfo(
            context.getAccountId());
        Map<String, Object> updatedContent = new HashMap<>(sectorData.getContent());
        updatedContent.put("unpaidAmount", unpaidInfo.getTotalAmount());
        updatedContent.put("unpaidDetails", unpaidInfo.getDetails());

        return ProcessedSector.builder()
            .sectorId(sectorData.getSectorId())
            .content(updatedContent)
            .build();
    }
}
```


## 데이터 모델 (Data Models)

### 1. 섹터 데이터 테이블 (BILL_SECTOR_DATA)

Legacy의 항목1~항목100 고정 컬럼 방식을 JSON 단일 컬럼으로 전환한다.

```sql
CREATE TABLE BILL_SECTOR_DATA (
    BILL_ACCT_ID     VARCHAR2(20)   NOT NULL,  -- 청구계정ID
    TENANT_ID        VARCHAR2(20)   NOT NULL,  -- 테넌트ID
    BILL_TYPE_CD     VARCHAR2(10)   NOT NULL,  -- 청구서유형 코드 (WIRELESS/INTEGRATED/MVNO)
    SECTOR_ID        VARCHAR2(10)   NOT NULL,  -- 섹터ID
    BILL_YM          VARCHAR2(6)    NOT NULL,  -- 청구년월 (YYYYMM)
    CONTENT          CLOB           NOT NULL,  -- 섹터 데이터 JSON
    CONSTRAINT PK_BILL_SECTOR_DATA
        PRIMARY KEY (BILL_ACCT_ID, TENANT_ID, BILL_TYPE_CD, SECTOR_ID, BILL_YM),
    CONSTRAINT CK_CONTENT_JSON
        CHECK (CONTENT IS JSON)
);

-- chunk 단위 IN 조건 조회를 위한 인덱스
CREATE INDEX IDX_BILL_SECTOR_DATA_01
    ON BILL_SECTOR_DATA (BILL_YM, TENANT_ID, BILL_ACCT_ID);
```

CONTENT 컬럼 예시 (S001 요약 섹터):
```json
{
  "accountId": "1000000001",
  "contractCount": 3,
  "billedAmount": 55000,
  "unpaidAmount": 0,
  "paymentDueDate": "20250715"
}
```

### 2. 섹터 레이아웃 메타 테이블 (BILL_SECTOR_LAYOUT)

섹터별 JSON 스키마를 메타 정보로 관리한다. Legacy에서 엑셀로 관리하던 항목 매핑 정보를 시스템화한다.

```sql
CREATE TABLE BILL_SECTOR_LAYOUT (
    TENANT_ID        VARCHAR2(20)   NOT NULL,  -- 테넌트ID
    BILL_TYPE_CD     VARCHAR2(10)   NOT NULL,  -- 청구서유형 코드
    SECTOR_ID        VARCHAR2(10)   NOT NULL,  -- 섹터ID
    SECTOR_NM        VARCHAR2(100)  NOT NULL,  -- 섹터명
    LAYOUT_SCHEMA    CLOB           NOT NULL,  -- JSON 스키마 정의
    DISPLAY_ORDER    NUMBER(5)      NOT NULL,  -- 표시 순서
    USE_YN           CHAR(1)        DEFAULT 'Y' NOT NULL,  -- 사용 여부
    REG_DT           TIMESTAMP      DEFAULT SYSTIMESTAMP,
    MOD_DT           TIMESTAMP      DEFAULT SYSTIMESTAMP,
    CONSTRAINT PK_BILL_SECTOR_LAYOUT
        PRIMARY KEY (TENANT_ID, BILL_TYPE_CD, SECTOR_ID),
    CONSTRAINT CK_LAYOUT_SCHEMA_JSON
        CHECK (LAYOUT_SCHEMA IS JSON)
);
```

LAYOUT_SCHEMA 컬럼 예시:
```json
{
  "fields": [
    {"name": "accountId", "type": "string", "label": "청구계정ID", "required": true},
    {"name": "contractCount", "type": "integer", "label": "계약건수", "required": true},
    {"name": "billedAmount", "type": "long", "label": "청구금액", "required": true},
    {"name": "unpaidAmount", "type": "long", "label": "미납금액", "required": false},
    {"name": "paymentDueDate", "type": "string", "label": "납기일", "required": false}
  ]
}
```

### 3. 기준정보 테이블 (BILL_REFERENCE_DATA)

```sql
CREATE TABLE BILL_REFERENCE_DATA (
    CATEGORY         VARCHAR2(50)   NOT NULL,  -- 기준정보 분류 (예: ITEM_NAME, SECTOR_LABEL)
    CODE             VARCHAR2(50)   NOT NULL,  -- 코드
    NAME             VARCHAR2(200)  NOT NULL,  -- 명칭
    DESCRIPTION      VARCHAR2(500),            -- 설명
    TENANT_ID        VARCHAR2(20),             -- 테넌트ID (NULL이면 공통)
    USE_YN           CHAR(1)        DEFAULT 'Y' NOT NULL,
    CONSTRAINT PK_BILL_REFERENCE_DATA
        PRIMARY KEY (CATEGORY, CODE)
);
```

### 4. 청구 대상 테이블 (BILL_TARGET)

```sql
CREATE TABLE BILL_TARGET (
    BILL_YM          VARCHAR2(6)    NOT NULL,  -- 청구년월
    BILL_ACCT_ID     VARCHAR2(20)   NOT NULL,  -- 청구계정ID
    TENANT_ID        VARCHAR2(20)   NOT NULL,  -- 테넌트ID
    BILL_TYPE_CD     VARCHAR2(10),             -- 청구서유형 (배치 처리 시 결정)
    PROCESS_STATUS   VARCHAR2(10)   DEFAULT 'READY',  -- 처리상태
    CONSTRAINT PK_BILL_TARGET
        PRIMARY KEY (BILL_YM, BILL_ACCT_ID)
);
```

### 5. Java 도메인 모델

#### DTO (billdoc-api 모듈)

```java
// TMF678 호환 청구서 발행 요청
@Data
@Builder
public class BillDocRequest {
    private String billYm;                // 청구년월
    private String billAccountId;         // 청구계정ID
    private String tenantId;              // 테넌트ID
    private boolean reissue;              // 재발행 여부
    private List<Contract> contracts;     // 계약 목록
}

// TMF678 호환 청구서 발행 응답
@Data
@Builder
public class BillDocResponse {
    private String id;                    // TMF678: id
    private String href;                  // TMF678: href
    private String billNo;               // 청구서 번호
    private String billingAccountId;     // TMF678: billingAccount.id
    private String billDate;             // TMF678: billDate
    private BillTypeCode billType;       // 청구서 유형
    private String state;                // TMF678: state
    private Money amountDue;             // TMF678: amountDue
    private List<ProcessedSector> sectors; // 섹터별 처리 결과
}

// 청구서 유형 enum
public enum BillTypeCode {
    WIRELESS("무선 청구서"),
    INTEGRATED("통합 청구서"),
    MVNO("MVNO 청구서");

    private final String description;
}

// 계약 유형 enum
public enum ContractType {
    WIRELESS,    // 무선
    WIRED,       // 유선
    NON_LINE,    // 비회선
    MVNO         // MVNO
}
```

#### 내부 도메인 모델 (billdoc-impl 모듈)

```java
// 섹터 데이터 DB 행 매핑
@Data
public class SectorDataRow {
    private String billAccountId;
    private String tenantId;
    private String billTypeCd;
    private String sectorId;
    private String billYm;
    private String content;  // JSON 문자열 (Oracle CLOB)
}

// 처리된 섹터 결과
@Data
@Builder
public class ProcessedSector {
    private String sectorId;
    private String sectorName;
    private int displayOrder;
    private Map<String, Object> content;
}

// 청구서 조립 컨텍스트
@Data
@Builder
public class BillDocContext {
    private String accountId;
    private String tenantId;
    private BillTypeCode billType;
    private boolean reissue;
    private Map<String, SectorLayoutMeta> layoutMetaMap;
}

// 섹터 레이아웃 메타 정보
@Data
public class SectorLayoutMeta {
    private String tenantId;
    private String billTypeCd;
    private String sectorId;
    private String sectorName;
    private String layoutSchema;  // JSON 스키마 문자열
    private int displayOrder;
}
```

### 6. MyBatis 매퍼

```java
@Mapper
public interface SectorDataMapper {

    /**
     * chunk 단위 IN 조건으로 섹터 데이터 일괄 조회
     */
    List<SectorDataRow> selectByAccountIds(
        @Param("billYm") String billYm,
        @Param("tenantId") String tenantId,
        @Param("accountIds") List<String> accountIds
    );

    /**
     * 단건 청구계정의 섹터 데이터 조회 (재발행용)
     */
    List<SectorDataRow> selectByAccountId(
        @Param("billYm") String billYm,
        @Param("tenantId") String tenantId,
        @Param("accountId") String accountId
    );
}

@Mapper
public interface BillTargetMapper {

    /**
     * 청구 대상 청구계정 목록 조회 (배치용, 페이징)
     */
    List<BillTargetRow> selectBillTargets(
        @Param("billYm") String billYm,
        @Param("tenantId") String tenantId,
        @Param("offset") int offset,
        @Param("limit") int limit
    );
}

@Mapper
public interface SectorLayoutMapper {

    /**
     * 테넌트 + 청구서유형별 섹터 레이아웃 메타 조회
     */
    List<SectorLayoutMeta> selectLayouts(
        @Param("tenantId") String tenantId,
        @Param("billTypeCd") String billTypeCd
    );
}
```

### 7. MyBatis XML 매퍼 (섹터 데이터 조회)

```xml
<!-- SectorDataMapper.xml -->
<select id="selectByAccountIds" resultType="SectorDataRow">
    SELECT BILL_ACCT_ID   AS billAccountId,
           TENANT_ID      AS tenantId,
           BILL_TYPE_CD   AS billTypeCd,
           SECTOR_ID      AS sectorId,
           BILL_YM        AS billYm,
           CONTENT        AS content
      FROM BILL_SECTOR_DATA
     WHERE BILL_YM   = #{billYm}
       AND TENANT_ID = #{tenantId}
       AND BILL_ACCT_ID IN
           <foreach collection="accountIds" item="id" open="(" separator="," close=")">
               #{id}
           </foreach>
     ORDER BY BILL_ACCT_ID, SECTOR_ID
</select>
```


## 정확성 속성 (Correctness Properties)

*정확성 속성(Property)이란 시스템의 모든 유효한 실행에서 참이어야 하는 특성 또는 동작을 의미한다. 속성은 사람이 읽을 수 있는 명세와 기계가 검증할 수 있는 정확성 보장 사이의 다리 역할을 한다.*

### Property 1: 청구서 유형 결정의 완전성

*임의의* 비어있지 않은 계약 목록에 대해, 모든 계약이 WIRELESS이면 WIRELESS를, 모든 계약이 MVNO이면 MVNO를, WIRELESS와 WIRED/NON_LINE이 혼합되어 있으면 INTEGRATED를 반환해야 한다.

**Validates: Requirements 2.1, 2.2, 2.3**

### Property 2: 테넌트-청구서유형별 섹터 레이아웃 독립성

*임의의* 두 개의 서로 다른 (테넌트ID, 청구서유형) 조합과 동일한 sector_id에 대해, 각 조합에 정의된 섹터_레이아웃을 적용하여 청구서를 발행하면, 각각의 결과는 해당 조합의 레이아웃에 따라 독립적으로 생성되어야 한다.

**Validates: Requirements 1.1, 1.2, 1.3, 2.4, 3.2**

### Property 3: JSON 파싱/직렬화 라운드트립

*임의의* 유효한 섹터_데이터 Map<String, Object>에 대해, serialize(data)로 직렬화한 후 parse(json)로 파싱하면 원본 데이터와 동등한 객체가 생성되어야 한다.

**Validates: Requirements 5.1, 5.3, 5.4**

### Property 4: 유효하지 않은 JSON 파싱 시 오류 메시지 포함

*임의의* 유효하지 않은 JSON 문자열과 임의의 sector_id, 청구계정ID에 대해, 파싱 시 발생하는 예외 메시지에 해당 sector_id와 청구계정ID가 포함되어야 한다.

**Validates: Requirements 5.2**

### Property 5: 동적 콘텐츠 영역의 필드 유연성

*임의의* 키-값 쌍 집합을 포함하는 JSON 문자열에 대해, 파싱 후 Map<String, Object>에서 모든 키에 대해 키 기반 접근으로 원본 값을 조회할 수 있어야 한다. 새로운 키가 추가되어도 기존 키의 접근에 영향을 주지 않아야 한다.

**Validates: Requirements 4.3, 4.4, 10.2, 10.3**

### Property 6: 타입 래퍼 클래스의 정확성

*임의의* 유효한 Map<String, Object> 데이터에 대해, 타입 래퍼 클래스의 getter 메서드가 반환하는 값은 Map에서 해당 키로 조회한 값과 타입 변환 후 동일해야 한다.

**Validates: Requirements 10.4**

### Property 7: 조립기의 프로세서 순회 완전성

*임의의* 섹터_프로세서 목록과 섹터 데이터 목록에 대해, 조립기가 생성한 청구서의 섹터 수는 입력 섹터 데이터 수와 동일해야 하며, 각 섹터 데이터는 대응하는 프로세서에 의해 처리되어야 한다.

**Validates: Requirements 8.1, 8.2**

### Property 8: 재발행 모드에서의 프로세서 교체

*임의의* 재발행 전용 프로세서가 등록된 sector_id에 대해, 재발행 모드로 청구서를 발행하면 해당 섹터는 재발행 전용 프로세서에 의해 처리되어야 하고, 비재발행 모드에서는 기본 프로세서에 의해 처리되어야 한다.

**Validates: Requirements 6.2**

### Property 9: 기준정보 캐시 적재/조회 일관성

*임의의* 기준정보 데이터 집합에 대해, loadAll()로 일괄 적재한 후 각 기준정보를 조회하면 원본 데이터와 동일한 값이 반환되어야 한다.

**Validates: Requirements 7.1, 7.2, 7.3**

### Property 10: chunk 분할 조회의 정확성

*임의의* 청구계정ID 목록과 양의 정수 chunk 크기에 대해, 목록을 chunk 단위로 분할하여 각각 조회한 결과를 합치면 전체 목록을 한 번에 조회한 결과와 동일해야 한다.

**Validates: Requirements 9.2**

### Property 11: 섹터 데이터 저장 시 필요 항목만 포함

*임의의* 섹터 레이아웃 메타 정보와 섹터 데이터에 대해, 저장된 JSON 내용의 키 집합은 해당 섹터 레이아웃에 정의된 필드 이름 집합의 부분집합이어야 한다.

**Validates: Requirements 4.2**


## 오류 처리 (Error Handling)

### 오류 분류

| 오류 유형 | 발생 시점 | 처리 방식 |
|-----------|-----------|-----------|
| `SectorParseException` | JSON 파싱 실패 | sector_id, 청구계정ID 포함 로그 기록 후 해당 섹터 스킵 또는 실패 처리 |
| `SectorSerializeException` | JSON 직렬화 실패 | 로그 기록 후 예외 전파 |
| `BillTypeResolveException` | 청구서 유형 결정 불가 | 계약 구성 정보 포함 로그 기록 후 예외 전파 |
| `SectorProcessException` | 섹터 프로세서 처리 실패 | sector_id 포함 로그 기록, 해당 섹터 스킵 후 나머지 섹터 계속 처리 |
| `ReferenceDataNotFoundException` | 기준정보 미존재 | category, code 포함 로그 기록, 기본값 또는 코드 자체를 반환 |
| `ChunkQueryException` | chunk 조회 실패 | 해당 chunk 재시도 후 실패 시 배치 중단 |

### 오류 처리 전략

```java
// 섹터 처리 시 개별 섹터 실패가 전체 청구서 발행을 중단하지 않도록 한다
public BillDocument assemble(BillTypeCode billType,
                              List<SectorData> sectorDataList,
                              BillDocContext context) {
    List<ProcessedSector> sectors = new ArrayList<>();
    List<SectorError> errors = new ArrayList<>();

    for (SectorData sd : sectorDataList) {
        try {
            SectorProcessor processor = processorMap.getOrDefault(
                sd.getSectorId(), processorMap.get("DEFAULT"));
            sectors.add(processor.process(sd, context));
        } catch (SectorProcessException e) {
            log.warn("섹터 처리 실패 [sectorId={}, accountId={}]: {}",
                sd.getSectorId(), context.getAccountId(), e.getMessage());
            errors.add(new SectorError(sd.getSectorId(), e.getMessage()));
        }
    }

    return BillDocument.builder()
        .billType(billType)
        .sectors(sectors)
        .errors(errors)
        .build();
}
```

### 배치 처리 시 오류 격리

- 개별 청구계정의 청구서 발행 실패가 다른 청구계정의 처리에 영향을 주지 않는다
- 실패한 청구계정은 BILL_TARGET 테이블의 PROCESS_STATUS를 'ERROR'로 갱신한다
- 배치 완료 후 실패 건수와 상세 오류 로그를 집계하여 보고한다

## 테스트 전략 (Testing Strategy)

### 이중 테스트 접근법

본 시스템은 단위 테스트와 속성 기반 테스트(Property-Based Testing)를 병행하여 포괄적인 테스트 커버리지를 확보한다.

### 속성 기반 테스트 (Property-Based Testing)

- **라이브러리**: [jqwik](https://jqwik.net/) (Java용 PBT 라이브러리)
- **최소 반복 횟수**: 각 속성 테스트당 100회 이상
- **태그 형식**: `Feature: billdoc-issuance, Property {번호}: {속성 설명}`
- **각 정확성 속성은 반드시 하나의 속성 기반 테스트로 구현한다**

#### 속성 테스트 대상

| Property | 테스트 클래스 | 생성기 |
|----------|--------------|--------|
| Property 1 | `BillTypeResolverPropertyTest` | 임의의 ContractType 목록 생성 |
| Property 2 | `SectorLayoutIsolationPropertyTest` | 임의의 (tenantId, billType, sectorId) 조합 생성 |
| Property 3 | `SectorJsonRoundTripPropertyTest` | 임의의 Map<String, Object> 생성 (String, Number, Boolean, null, 중첩 Map, List) |
| Property 4 | `SectorJsonErrorPropertyTest` | 임의의 유효하지 않은 문자열 생성 |
| Property 5 | `DynamicContentPropertyTest` | 임의의 키-값 쌍 집합 생성 |
| Property 6 | `TypeWrapperPropertyTest` | 임의의 Map 데이터 생성 |
| Property 7 | `AssemblerCompletenessPropertyTest` | 임의의 SectorProcessor 목록 + SectorData 목록 생성 |
| Property 8 | `ReissueProcessorPropertyTest` | 임의의 sector_id + 재발행 모드 조합 생성 |
| Property 9 | `ReferenceDataCachePropertyTest` | 임의의 (category, code, name) 데이터 집합 생성 |
| Property 10 | `ChunkQueryPropertyTest` | 임의의 청구계정ID 목록 + chunk 크기 생성 |
| Property 11 | `SectorDataContentPropertyTest` | 임의의 레이아웃 메타 + 섹터 데이터 생성 |

#### 속성 테스트 예시

```java
// Feature: billdoc-issuance, Property 1: 청구서 유형 결정의 완전성
class BillTypeResolverPropertyTest {

    private final BillTypeResolver resolver = new BillTypeResolver();

    @Property(tries = 100)
    void wirelessOnlyContractsShouldResolveToWireless(
            @ForAll @Size(min = 1, max = 20) List<@From("wirelessContract") Contract> contracts) {
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.WIRELESS);
    }

    @Property(tries = 100)
    void mvnoOnlyContractsShouldResolveToMvno(
            @ForAll @Size(min = 1, max = 20) List<@From("mvnoContract") Contract> contracts) {
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.MVNO);
    }

    @Property(tries = 100)
    void mixedContractsShouldResolveToIntegrated(
            @ForAll @Size(min = 1, max = 10) List<@From("wirelessContract") Contract> wireless,
            @ForAll @Size(min = 1, max = 10) List<@From("nonWirelessContract") Contract> nonWireless) {
        List<Contract> mixed = new ArrayList<>(wireless);
        mixed.addAll(nonWireless);
        assertThat(resolver.resolve(mixed)).isEqualTo(BillTypeCode.INTEGRATED);
    }
}
```

```java
// Feature: billdoc-issuance, Property 3: JSON 파싱/직렬화 라운드트립
class SectorJsonRoundTripPropertyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SectorJsonParser parser = new SectorJsonParser(objectMapper);
    private final SectorJsonSerializer serializer = new SectorJsonSerializer(objectMapper);

    @Property(tries = 100)
    void parseSerializeRoundTrip(
            @ForAll("sectorDataMap") Map<String, Object> original) {
        String json = serializer.serialize(original);
        Map<String, Object> parsed = parser.parse(json, "TEST_SECTOR", "TEST_ACCOUNT");
        assertThat(parsed).isEqualTo(original);
    }

    @Provide
    Arbitrary<Map<String, Object>> sectorDataMap() {
        return Arbitraries.maps(
            Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(20),
            Arbitraries.oneOf(
                Arbitraries.strings().ofMaxLength(100).map(s -> (Object) s),
                Arbitraries.integers().map(i -> (Object) i),
                Arbitraries.longs().map(l -> (Object) l),
                Arbitraries.of(true, false).map(b -> (Object) b)
            )
        ).ofMinSize(1).ofMaxSize(30);
    }
}
```

### 단위 테스트 (Unit Testing)

- **라이브러리**: JUnit 5 + AssertJ + Mockito
- 단위 테스트는 구체적인 예제, 경계값, 오류 조건에 집중한다
- 속성 테스트가 커버하는 범용적 입력 검증은 단위 테스트에서 중복하지 않는다

#### 단위 테스트 대상

| 테스트 대상 | 테스트 항목 |
|------------|------------|
| `BillTypeResolver` | 빈 계약 목록 시 예외 발생, 유선만 존재하는 경우 등 경계 케이스 |
| `SectorJsonParser` | 빈 JSON 객체 `{}` 파싱, 중첩 JSON 파싱, null 값 처리 |
| `BillDocAssembler` | 프로세서 미등록 섹터의 기본 처리, 섹터 처리 실패 시 스킵 동작 |
| `ReferenceDataCache` | loadAll 후 clear 동작, 캐시 미스 시 DB 조회 동작 |
| `SummarySectorWrapper` | 특정 필드 누락 시 기본값 반환 |

### 통합 테스트

- MyBatis 매퍼의 SQL 정확성 검증 (H2 또는 Oracle 테스트 컨테이너)
- chunk 단위 IN 조건 조회의 실제 DB 동작 검증
- Spring Context 로딩 및 빈 주입 검증

