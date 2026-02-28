package com.billing.billdoc.api.dto;

/**
 * 계약 유형.
 * 청구계정에 종속되는 개별 서비스 가입의 유형을 나타낸다.
 */
public enum ContractType {

    /** 무선 */
    WIRELESS,

    /** 유선 */
    WIRED,

    /** 비회선 */
    NON_LINE,

    /** MVNO */
    MVNO
}
