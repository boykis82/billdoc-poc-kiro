package com.billing.billdoc.impl.processor.reissue;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.ProcessedSector;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.api.dto.SectorLayoutMeta;
import com.billing.billdoc.api.spi.SectorProcessor;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 재발행 전용 미납 섹터 프로세서.
 * <p>
 * 정기청구서에서는 DefaultSectorProcessor가 S003을 처리하지만,
 * 재발행 시에는 이 프로세서가 실시간 미납 정보를 조회하여 현행화한다.
 * {@code billdoc.mode=reissue} 설정 시에만 빈으로 등록된다.
 */
@Component
@ConditionalOnProperty(name = "billdoc.mode", havingValue = "reissue")
@RequiredArgsConstructor
public class UnpaidSectorProcessor implements SectorProcessor {

    private final UnpaidInfoService unpaidInfoService;

    @Override
    public String getSectorId() {
        return "S003";
    }

    @Override
    public ProcessedSector process(SectorData sectorData, BillDocContext context) {
        UnpaidInfo unpaidInfo = unpaidInfoService.getCurrentUnpaidInfo(context.getAccountId());

        Map<String, Object> updatedContent = new HashMap<>(sectorData.getContent());
        updatedContent.put("unpaidAmount", unpaidInfo.getTotalAmount());
        updatedContent.put("unpaidDetails", unpaidInfo.getDetails());

        SectorLayoutMeta layoutMeta = resolveLayoutMeta(sectorData.getSectorId(), context);
        String sectorName = layoutMeta != null ? layoutMeta.getSectorName() : sectorData.getSectorId();
        int displayOrder = layoutMeta != null ? layoutMeta.getDisplayOrder() : 0;

        return ProcessedSector.builder()
                .sectorId(sectorData.getSectorId())
                .sectorName(sectorName)
                .displayOrder(displayOrder)
                .content(updatedContent)
                .build();
    }

    /**
     * 컨텍스트에서 해당 섹터의 레이아웃 메타 정보를 조회한다.
     */
    private SectorLayoutMeta resolveLayoutMeta(String sectorId, BillDocContext context) {
        if (context.getLayoutMetaMap() == null) {
            return null;
        }
        return context.getLayoutMetaMap().get(sectorId);
    }
}
