package com.billing.billdoc.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 계약 정보.
 * 청구계정에 종속되는 개별 서비스 가입 단위를 나타낸다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Contract {

    /** 계약 유형 (무선, 유선, 비회선, MVNO) */
    private ContractType type;
}
