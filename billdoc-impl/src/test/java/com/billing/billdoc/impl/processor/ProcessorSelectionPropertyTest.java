package com.billing.billdoc.impl.processor;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.ProcessedSector;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.api.spi.SectorProcessor;
import net.jqwik.api.*;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 8: 재발행 모드에서의 프로세서 교체.
 * 임의의 sector_id + 재발행 모드 조합에 대해 올바른 프로세서가 선택되는지 검증한다.
 * BillDocConfig의 processorMap 구성 로직을 시뮬레이션한다.
 */
class ProcessorSelectionPropertyTest {

    /**
     * 재발행 모드에서 S003 섹터는 UnpaidSectorProcessor(order=-1)가
     * DefaultSectorProcessor(order=0)보다 우선 선택되어야 한다.
     */
    @Property(tries = 100)
    void reissueModeShouldSelectHigherPriorityProcessor(
            @ForAll("sectorIds") String sectorId) {

        // 기본 프로세서 (order=0)
        SectorProcessor defaultProc = stubProcessor("DEFAULT", 0, "default");
        // S003 기본 프로세서 (order=0)
        SectorProcessor s003Default = stubProcessor("S003", 0, "s003-default");
        // S003 재발행 프로세서 (order=-1, 우선순위 높음)
        SectorProcessor s003Reissue = stubProcessor("S003", -1, "s003-reissue");

        // BillDocConfig.processorMap 구성 로직 시뮬레이션
        // 동일 sectorId에 대해 order가 낮은(우선순위 높은) 프로세서 선택
        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put(defaultProc.getSectorId(), defaultProc);
        putWithPriority(processorMap, s003Default);
        putWithPriority(processorMap, s003Reissue);

        if ("S003".equals(sectorId)) {
            // S003은 재발행 프로세서가 선택되어야 함
            SectorProcessor selected = processorMap.getOrDefault(sectorId, defaultProc);
            assertThat(selected.getOrder()).isEqualTo(-1);
        } else {
            // 다른 섹터는 DEFAULT 폴백
            SectorProcessor selected = processorMap.getOrDefault(sectorId, defaultProc);
            assertThat(selected.getSectorId()).isEqualTo("DEFAULT");
        }
    }

    /**
     * 비재발행 모드에서는 S003에 기본 프로세서만 등록되어야 한다.
     */
    @Property(tries = 100)
    void normalModeShouldUseDefaultProcessor(
            @ForAll("sectorIds") String sectorId) {

        SectorProcessor defaultProc = stubProcessor("DEFAULT", 0, "default");
        SectorProcessor s003Default = stubProcessor("S003", 0, "s003-default");

        // 비재발행 모드: 재발행 프로세서 미등록
        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put(defaultProc.getSectorId(), defaultProc);
        putWithPriority(processorMap, s003Default);

        if ("S003".equals(sectorId)) {
            SectorProcessor selected = processorMap.getOrDefault(sectorId, defaultProc);
            assertThat(selected.getOrder()).isEqualTo(0);
        } else {
            SectorProcessor selected = processorMap.getOrDefault(sectorId, defaultProc);
            assertThat(selected.getSectorId()).isEqualTo("DEFAULT");
        }
    }

    private void putWithPriority(Map<String, SectorProcessor> map, SectorProcessor processor) {
        map.merge(processor.getSectorId(), processor,
                (existing, replacement) ->
                        existing.getOrder() <= replacement.getOrder() ? existing : replacement);
    }

    private SectorProcessor stubProcessor(String sectorId, int order, String label) {
        return new SectorProcessor() {
            @Override
            public String getSectorId() { return sectorId; }

            @Override
            public int getOrder() { return order; }

            @Override
            public ProcessedSector process(SectorData sectorData, BillDocContext context) {
                return ProcessedSector.builder()
                        .sectorId(sectorId)
                        .sectorName(label)
                        .content(sectorData.getContent())
                        .build();
            }
        };
    }

    @Provide
    Arbitrary<String> sectorIds() {
        return Arbitraries.of("S001", "S002", "S003", "S004", "S010", "S099");
    }
}
