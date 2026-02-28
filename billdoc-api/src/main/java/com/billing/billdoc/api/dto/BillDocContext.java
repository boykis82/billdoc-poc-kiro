package com.billing.billdoc.api.dto;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 청구서 조립 컨텍스트.
 * 청구서 조립 과정에서 섹터 프로세서에 전달되는 공통 컨텍스트 정보를 담는다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillDocContext {

    /** 청구계정 ID */
    private String accountId;

    /** 테넌트 ID */
    private String tenantId;

    /** 청구서 유형 */
    private BillTypeCode billType;

    /** 재발행 여부 */
    private boolean reissue;

    /** 섹터 레이아웃 메타 정보 맵 (key: sectorId) */
    private Map<String, SectorLayoutMeta> layoutMetaMap;
}
