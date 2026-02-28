package com.billing.billdoc.impl.mapper;

import lombok.Data;

/**
 * 섹터 데이터 DB 행 매핑 모델.
 */
@Data
public class SectorDataRow {
    private String billAccountId;
    private String tenantId;
    private String billTypeCd;
    private String sectorId;
    private String billYm;
    private String content;
}
