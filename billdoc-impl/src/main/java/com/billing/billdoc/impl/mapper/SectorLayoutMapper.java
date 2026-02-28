package com.billing.billdoc.impl.mapper;

import com.billing.billdoc.api.dto.SectorLayoutMeta;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 섹터 레이아웃 메타 조회 MyBatis 매퍼.
 */
@Mapper
public interface SectorLayoutMapper {

    /**
     * 테넌트 + 청구서유형별 섹터 레이아웃 메타 조회.
     */
    List<SectorLayoutMeta> selectLayouts(
            @Param("tenantId") String tenantId,
            @Param("billTypeCd") String billTypeCd
    );
}
