package com.billing.billdoc.impl.mapper;

import lombok.Data;

/**
 * 청구 대상 DB 행 매핑 모델.
 */
@Data
public class BillTargetRow {
    private String billYm;
    private String billAccountId;
    private String tenantId;
    private String billTypeCd;
    private String processStatus;
}
