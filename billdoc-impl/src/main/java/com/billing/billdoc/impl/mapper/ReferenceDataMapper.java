package com.billing.billdoc.impl.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 기준정보 조회 MyBatis 매퍼.
 */
@Mapper
public interface ReferenceDataMapper {

    /**
     * 전체 기준정보 조회 (배치 캐시 적재용).
     */
    List<ReferenceDataRow> selectAll();

    /**
     * 단건 기준정보 조회 (캐시 미스 대응).
     */
    String selectByKey(@Param("category") String category, @Param("code") String code);
}
