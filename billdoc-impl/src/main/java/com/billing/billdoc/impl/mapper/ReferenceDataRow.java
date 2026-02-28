package com.billing.billdoc.impl.mapper;

import lombok.Data;

/**
 * 기준정보 DB 행 매핑 모델.
 */
@Data
public class ReferenceDataRow {
    private String category;
    private String code;
    private String name;
}
