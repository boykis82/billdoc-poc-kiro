package com.billing.billdoc.impl.processor.reissue;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 미납 정보 DTO.
 * <p>
 * 재발행 시 실시간으로 조회되는 미납 정보를 담는다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnpaidInfo {

    /** 미납 총액 */
    private Long totalAmount;

    /** 미납 상세 내역 */
    private List<String> details;
}
