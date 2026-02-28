-- ============================================================
-- 청구서 발행 시스템 (billdoc) DDL 스크립트
-- DBMS: Oracle
-- 설명: 청구서 발행 모듈에 필요한 테이블 및 인덱스 생성
-- ============================================================

-- ------------------------------------------------------------
-- 1. BILL_SECTOR_DATA: 섹터 데이터 테이블
--    Legacy의 항목1~항목100 고정 컬럼 방식을 JSON 단일 컬럼으로 전환한다.
--    청구계정별, 섹터별 실제 청구서 인쇄 데이터를 JSON 형태로 저장한다.
-- ------------------------------------------------------------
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

COMMENT ON TABLE BILL_SECTOR_DATA IS '섹터 데이터 - 청구계정별 섹터 인쇄 데이터를 JSON으로 저장';
COMMENT ON COLUMN BILL_SECTOR_DATA.BILL_ACCT_ID IS '청구계정ID';
COMMENT ON COLUMN BILL_SECTOR_DATA.TENANT_ID IS '테넌트ID';
COMMENT ON COLUMN BILL_SECTOR_DATA.BILL_TYPE_CD IS '청구서유형 코드 (WIRELESS/INTEGRATED/MVNO)';
COMMENT ON COLUMN BILL_SECTOR_DATA.SECTOR_ID IS '섹터ID';
COMMENT ON COLUMN BILL_SECTOR_DATA.BILL_YM IS '청구년월 (YYYYMM)';
COMMENT ON COLUMN BILL_SECTOR_DATA.CONTENT IS '섹터 데이터 JSON 내용';

-- chunk 단위 IN 조건 조회를 위한 인덱스
CREATE INDEX IDX_BILL_SECTOR_DATA_01
    ON BILL_SECTOR_DATA (BILL_YM, TENANT_ID, BILL_ACCT_ID);

-- ------------------------------------------------------------
-- 2. BILL_SECTOR_LAYOUT: 섹터 레이아웃 메타 테이블
--    섹터별 JSON 스키마를 메타 정보로 관리한다.
--    Legacy에서 엑셀로 관리하던 항목 매핑 정보를 시스템화한다.
-- ------------------------------------------------------------
CREATE TABLE BILL_SECTOR_LAYOUT (
    TENANT_ID        VARCHAR2(20)   NOT NULL,  -- 테넌트ID
    BILL_TYPE_CD     VARCHAR2(10)   NOT NULL,  -- 청구서유형 코드
    SECTOR_ID        VARCHAR2(10)   NOT NULL,  -- 섹터ID
    SECTOR_NM        VARCHAR2(100)  NOT NULL,  -- 섹터명
    LAYOUT_SCHEMA    CLOB           NOT NULL,  -- JSON 스키마 정의
    DISPLAY_ORDER    NUMBER(5)      NOT NULL,  -- 표시 순서
    USE_YN           CHAR(1)        DEFAULT 'Y' NOT NULL,  -- 사용 여부
    REG_DT           TIMESTAMP      DEFAULT SYSTIMESTAMP,   -- 등록일시
    MOD_DT           TIMESTAMP      DEFAULT SYSTIMESTAMP,   -- 수정일시
    CONSTRAINT PK_BILL_SECTOR_LAYOUT
        PRIMARY KEY (TENANT_ID, BILL_TYPE_CD, SECTOR_ID),
    CONSTRAINT CK_LAYOUT_SCHEMA_JSON
        CHECK (LAYOUT_SCHEMA IS JSON)
);

COMMENT ON TABLE BILL_SECTOR_LAYOUT IS '섹터 레이아웃 메타 - 섹터별 JSON 스키마 및 표시 설정 관리';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.TENANT_ID IS '테넌트ID';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.BILL_TYPE_CD IS '청구서유형 코드';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.SECTOR_ID IS '섹터ID';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.SECTOR_NM IS '섹터명';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.LAYOUT_SCHEMA IS 'JSON 스키마 정의';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.DISPLAY_ORDER IS '표시 순서';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.USE_YN IS '사용 여부 (Y/N)';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.REG_DT IS '등록일시';
COMMENT ON COLUMN BILL_SECTOR_LAYOUT.MOD_DT IS '수정일시';

-- ------------------------------------------------------------
-- 3. BILL_REFERENCE_DATA: 기준정보 테이블
--    청구서 항목명 등 청구서 작성에 필요한 코드성 참조 데이터를 관리한다.
-- ------------------------------------------------------------
CREATE TABLE BILL_REFERENCE_DATA (
    CATEGORY         VARCHAR2(50)   NOT NULL,  -- 기준정보 분류 (예: ITEM_NAME, SECTOR_LABEL)
    CODE             VARCHAR2(50)   NOT NULL,  -- 코드
    NAME             VARCHAR2(200)  NOT NULL,  -- 명칭
    DESCRIPTION      VARCHAR2(500),            -- 설명
    TENANT_ID        VARCHAR2(20),             -- 테넌트ID (NULL이면 공통)
    USE_YN           CHAR(1)        DEFAULT 'Y' NOT NULL,  -- 사용 여부
    CONSTRAINT PK_BILL_REFERENCE_DATA
        PRIMARY KEY (CATEGORY, CODE)
);

COMMENT ON TABLE BILL_REFERENCE_DATA IS '기준정보 - 청구서 항목명 등 코드성 참조 데이터';
COMMENT ON COLUMN BILL_REFERENCE_DATA.CATEGORY IS '기준정보 분류 (예: ITEM_NAME, SECTOR_LABEL)';
COMMENT ON COLUMN BILL_REFERENCE_DATA.CODE IS '코드';
COMMENT ON COLUMN BILL_REFERENCE_DATA.NAME IS '명칭';
COMMENT ON COLUMN BILL_REFERENCE_DATA.DESCRIPTION IS '설명';
COMMENT ON COLUMN BILL_REFERENCE_DATA.TENANT_ID IS '테넌트ID (NULL이면 공통)';
COMMENT ON COLUMN BILL_REFERENCE_DATA.USE_YN IS '사용 여부 (Y/N)';

-- ------------------------------------------------------------
-- 4. BILL_TARGET: 청구 대상 테이블
--    정기청구서 배치 처리 시 청구 대상 청구계정 목록을 관리한다.
-- ------------------------------------------------------------
CREATE TABLE BILL_TARGET (
    BILL_YM          VARCHAR2(6)    NOT NULL,  -- 청구년월
    BILL_ACCT_ID     VARCHAR2(20)   NOT NULL,  -- 청구계정ID
    TENANT_ID        VARCHAR2(20)   NOT NULL,  -- 테넌트ID
    BILL_TYPE_CD     VARCHAR2(10),             -- 청구서유형 (배치 처리 시 결정)
    PROCESS_STATUS   VARCHAR2(10)   DEFAULT 'READY',  -- 처리상태 (READY/PROCESSING/DONE/ERROR)
    CONSTRAINT PK_BILL_TARGET
        PRIMARY KEY (BILL_YM, BILL_ACCT_ID)
);

COMMENT ON TABLE BILL_TARGET IS '청구 대상 - 정기청구서 배치 처리 대상 청구계정 관리';
COMMENT ON COLUMN BILL_TARGET.BILL_YM IS '청구년월 (YYYYMM)';
COMMENT ON COLUMN BILL_TARGET.BILL_ACCT_ID IS '청구계정ID';
COMMENT ON COLUMN BILL_TARGET.TENANT_ID IS '테넌트ID';
COMMENT ON COLUMN BILL_TARGET.BILL_TYPE_CD IS '청구서유형 코드 (배치 처리 시 결정)';
COMMENT ON COLUMN BILL_TARGET.PROCESS_STATUS IS '처리상태 (READY/PROCESSING/DONE/ERROR)';
