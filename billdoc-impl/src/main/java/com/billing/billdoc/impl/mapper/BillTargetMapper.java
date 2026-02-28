package com.billing.billdoc.impl.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 청구 대상 조회 MyBatis 매퍼.
 */
@Mapper
public interface BillTargetMapper {

    /**
     * 청구 대상 청구계정 목록 페이징 조회 (배치용).
     */
    List<BillTargetRow> selectBillTargets(
            @Param("billYm") String billYm,
            @Param("tenantId") String tenantId,
            @Param("offset") int offset,
            @Param("limit") int limit
    );
}
