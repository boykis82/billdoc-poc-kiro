package com.billing.billdoc.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 섹터 처리 오류 정보.
 * 개별 섹터 처리 실패 시 오류 내용을 담는다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SectorError {

    /** 오류가 발생한 섹터 ID */
    private String sectorId;

    /** 오류 메시지 */
    private String message;
}
