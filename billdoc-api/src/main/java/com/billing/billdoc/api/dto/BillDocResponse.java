package com.billing.billdoc.api.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 청구서 발행 응답 DTO (TMF678 호환).
 * TMForum Customer Bill Management API (TMF678) 규격에 맞추어 설계되었다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillDocResponse {

    /** TMF678: id */
    private String id;

    /** TMF678: href */
    private String href;

    /** 청구서 번호 */
    private String billNo;

    /** TMF678: billingAccount.id */
    private String billingAccountId;

    /** TMF678: billDate */
    private String billDate;

    /** 청구서 유형 */
    private BillTypeCode billType;

    /** TMF678: state */
    private String state;

    /** TMF678: amountDue */
    private Money amountDue;

    /** 섹터별 처리 결과 */
    private List<ProcessedSector> sectors;
}
