package com.billing.billdoc.api.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 청구서 발행 요청 DTO (TMF678 호환).
 * 정기청구서 배치와 재발행청구서 온라인 모듈이 공통으로 사용한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillDocRequest {

    /** 청구년월 (YYYYMM) */
    private String billYm;

    /** 청구계정ID */
    private String billAccountId;

    /** 테넌트ID */
    private String tenantId;

    /** 재발행 여부 */
    private boolean reissue;

    /** 계약 목록 */
    private List<Contract> contracts;
}
