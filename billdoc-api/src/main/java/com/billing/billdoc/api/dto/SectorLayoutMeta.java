package com.billing.billdoc.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 섹터 레이아웃 메타 정보.
 * 테넌트 + 청구서유형별 섹터의 JSON 스키마 및 표시 정보를 담는다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SectorLayoutMeta {

    /** 테넌트 ID */
    private String tenantId;

    /** 청구서 유형 코드 */
    private String billTypeCd;

    /** 섹터 ID */
    private String sectorId;

    /** 섹터명 */
    private String sectorName;

    /** JSON 스키마 정의 문자열 */
    private String layoutSchema;

    /** 표시 순서 */
    private int displayOrder;
}
