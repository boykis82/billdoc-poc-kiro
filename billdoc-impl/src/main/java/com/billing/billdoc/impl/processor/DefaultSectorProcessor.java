package com.billing.billdoc.impl.processor;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.impl.cache.ReferenceDataCache;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 기본 섹터 프로세서.
 * <p>
 * 등록되지 않은 sector_id를 동적으로 처리하는 폴백 프로세서이다.
 * {@code Map<String, Object>} 기반 동적 바인딩으로 JSON 스키마 변경에 유연하게 대응한다.
 * 섹터 데이터의 content를 그대로 패스스루하며, 컨텍스트의 레이아웃 메타 정보(sectorName, displayOrder)를 적용한다.
 */
@Component
public class DefaultSectorProcessor extends AbstractSectorProcessor {

    public DefaultSectorProcessor(ReferenceDataCache referenceDataCache) {
        super(referenceDataCache);
    }

    @Override
    public String getSectorId() {
        return "DEFAULT";
    }

    /**
     * 섹터 데이터의 content를 그대로 패스스루한다.
     * Map 기반 동적 바인딩이므로 JSON 필드가 추가/변경되어도 코드 변경이 불필요하다.
     */
    @Override
    protected Map<String, Object> doProcess(SectorData sectorData, BillDocContext context) {
        if (sectorData.getContent() == null) {
            return new HashMap<>();
        }
        return new HashMap<>(sectorData.getContent());
    }
}
