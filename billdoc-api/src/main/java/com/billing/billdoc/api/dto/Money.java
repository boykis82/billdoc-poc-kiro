package com.billing.billdoc.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 금액 정보 (TMF678 호환).
 * 청구서의 청구 금액 등을 표현한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Money {

    /** 금액 단위 (예: KRW) */
    private String unit;

    /** 금액 값 */
    private float value;
}
