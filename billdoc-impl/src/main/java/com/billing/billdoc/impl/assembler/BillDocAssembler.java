package com.billing.billdoc.impl.assembler;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.BillDocument;
import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.ProcessedSector;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.api.dto.SectorError;
import com.billing.billdoc.api.spi.SectorProcessor;
import com.billing.billdoc.impl.processor.SectorProcessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 청구서 조립기.
 * <p>
 * 섹터_프로세서 목록을 외부에서 주입받아 순회하며 청구서를 조립한다.
 * 메인 흐름 코드는 섹터 추가/변경에 영향받지 않는다 (OCP 준수).
 * 개별 섹터 처리 실패 시 해당 섹터를 스킵하고 나머지 섹터를 계속 처리한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillDocAssembler {

    private final Map<String, SectorProcessor> processorMap;

    /**
     * 섹터 데이터 목록을 순회하며 각 섹터_프로세서에 위임하여 청구서를 조립한다.
     * 등록되지 않은 sector_id는 DefaultSectorProcessor("DEFAULT")로 폴백한다.
     * 개별 섹터 처리 실패 시 스킵 후 나머지 계속 처리하며, 오류 정보를 수집한다.
     *
     * @param billType       청구서 유형
     * @param sectorDataList 섹터 데이터 목록
     * @param context        청구서 조립 컨텍스트
     * @return 조립된 청구서 (처리된 섹터 목록 + 오류 목록)
     */
    public BillDocument assemble(BillTypeCode billType,
                                  List<SectorData> sectorDataList,
                                  BillDocContext context) {
        List<ProcessedSector> sectors = new ArrayList<>();
        List<SectorError> errors = new ArrayList<>();

        for (SectorData sd : sectorDataList) {
            try {
                SectorProcessor processor = processorMap.getOrDefault(
                        sd.getSectorId(), processorMap.get("DEFAULT"));
                sectors.add(processor.process(sd, context));
            } catch (SectorProcessException e) {
                log.warn("섹터 처리 실패 [sectorId={}, accountId={}]: {}",
                        sd.getSectorId(), context.getAccountId(), e.getMessage());
                errors.add(new SectorError(sd.getSectorId(), e.getMessage()));
            } catch (RuntimeException e) {
                log.warn("섹터 처리 중 예기치 않은 오류 [sectorId={}, accountId={}]: {}",
                        sd.getSectorId(), context.getAccountId(), e.getMessage());
                errors.add(new SectorError(sd.getSectorId(), e.getMessage()));
            }
        }

        return BillDocument.builder()
                .billType(billType)
                .sectors(sectors)
                .errors(errors)
                .build();
    }
}
