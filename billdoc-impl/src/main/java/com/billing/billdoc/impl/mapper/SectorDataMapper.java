package com.billing.billdoc.impl.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 섹터 데이터 조회 MyBatis 매퍼.
 */
@Mapper
public interface SectorDataMapper {

    /**
     * chunk 단위 IN 조건으로 섹터 데이터 일괄 조회 (배치용).
     */
    List<SectorDataRow> selectByAccountIds(
            @Param("billYm") String billYm,
            @Param("tenantId") String tenantId,
            @Param("accountIds") List<String> accountIds
    );

    /**
     * 단건 청구계정의 섹터 데이터 조회 (재발행용).
     */
    List<SectorDataRow> selectByAccountId(
            @Param("billYm") String billYm,
            @Param("tenantId") String tenantId,
            @Param("accountId") String accountId
    );
}
