package com.billing.billdoc.api.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 청구서 조립 결과 도메인 모델.
 * 청구서 조립기(BillDocAssembler)가 섹터 프로세서들을 순회하여 생성한 최종 결과를 담는다.
 * 처리된 섹터 목록과 처리 중 발생한 오류 목록을 포함한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillDocument {

    /** 청구서 유형 */
    private BillTypeCode billType;

    /** 처리된 섹터 목록 */
    private List<ProcessedSector> sectors;

    /** 섹터 처리 중 발생한 오류 목록 */
    private List<SectorError> errors;
}
