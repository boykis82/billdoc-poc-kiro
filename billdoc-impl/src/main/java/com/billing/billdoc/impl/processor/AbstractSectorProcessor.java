package com.billing.billdoc.impl.processor;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.ProcessedSector;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.api.dto.SectorLayoutMeta;
import com.billing.billdoc.api.spi.SectorProcessor;
import com.billing.billdoc.impl.cache.ReferenceDataCache;
import lombok.RequiredArgsConstructor;

import java.util.Map;

/**
 * 섹터 프로세서 추상 클래스.
 * <p>
 * 템플릿 메서드 패턴을 적용하여 공통 섹터 처리 로직(기준정보 조회, 레이아웃 메타 적용 등)을
 * 제공하고, 서브클래스에서 커스텀 처리 로직을 오버라이드할 수 있도록 한다.
 */
@RequiredArgsConstructor
public abstract class AbstractSectorProcessor implements SectorProcessor {

    protected final ReferenceDataCache referenceDataCache;

    /**
     * 섹터 데이터를 처리하여 인쇄용 결과를 생성한다.
     * 템플릿 메서드로서 공통 로직(레이아웃 메타 적용, 기준정보 조회)을 수행한 후
     * 서브클래스의 커스텀 처리를 호출한다.
     */
    @Override
    public ProcessedSector process(SectorData sectorData, BillDocContext context) {
        SectorLayoutMeta layoutMeta = resolveLayoutMeta(sectorData.getSectorId(), context);

        Map<String, Object> processedContent = doProcess(sectorData, context);

        String sectorName = layoutMeta != null ? layoutMeta.getSectorName() : sectorData.getSectorId();
        int displayOrder = layoutMeta != null ? layoutMeta.getDisplayOrder() : 0;

        return ProcessedSector.builder()
                .sectorId(sectorData.getSectorId())
                .sectorName(sectorName)
                .displayOrder(displayOrder)
                .content(processedContent)
                .build();
    }

    /**
     * 서브클래스에서 오버라이드하여 섹터별 커스텀 처리 로직을 구현한다.
     *
     * @param sectorData 원본 섹터 데이터
     * @param context    청구서 조립 컨텍스트
     * @return 처리된 콘텐츠 맵
     */
    protected abstract Map<String, Object> doProcess(SectorData sectorData, BillDocContext context);

    /**
     * 컨텍스트에서 해당 섹터의 레이아웃 메타 정보를 조회한다.
     *
     * @param sectorId 섹터 ID
     * @param context  청구서 조립 컨텍스트
     * @return 레이아웃 메타 정보 (없으면 null)
     */
    protected SectorLayoutMeta resolveLayoutMeta(String sectorId, BillDocContext context) {
        if (context.getLayoutMetaMap() == null) {
            return null;
        }
        return context.getLayoutMetaMap().get(sectorId);
    }

    /**
     * 기준정보를 조회한다.
     *
     * @param category 기준정보 분류
     * @param code     코드
     * @return 명칭 (없으면 null)
     */
    protected String lookupReferenceData(String category, String code) {
        return referenceDataCache.getReferenceData(category, code);
    }
}
