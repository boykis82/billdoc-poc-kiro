package com.billing.billdoc.api.dto;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 처리된 섹터 결과.
 * 섹터 프로세서에 의해 처리된 최종 인쇄용 섹터 데이터를 담는다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedSector {

    /** 섹터 ID */
    private String sectorId;

    /** 섹터명 */
    private String sectorName;

    /** 표시 순서 */
    private int displayOrder;

    /** 섹터 콘텐츠 (동적 키-값 데이터) */
    private Map<String, Object> content;
}
