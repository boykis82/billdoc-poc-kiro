package com.billing.billdoc.api.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 청구서 유형 코드.
 * 청구계정에 묶인 계약 구성에 따라 결정된다.
 */
@Getter
@RequiredArgsConstructor
public enum BillTypeCode {

    WIRELESS("무선 청구서"),
    INTEGRATED("통합 청구서"),
    MVNO("MVNO 청구서");

    private final String description;
}
