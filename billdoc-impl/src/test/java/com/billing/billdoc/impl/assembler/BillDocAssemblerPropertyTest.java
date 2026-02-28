package com.billing.billdoc.impl.assembler;

import com.billing.billdoc.api.dto.*;
import com.billing.billdoc.api.spi.SectorProcessor;
import net.jqwik.api.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 7: 조립기의 프로세서 순회 완전성.
 * 임의의 프로세서 목록 + 섹터 데이터 목록에 대해
 * 결과 섹터 수 + 오류 수 == 입력 섹터 수를 검증한다.
 */
class BillDocAssemblerPropertyTest {

    private final BillDocContext context = BillDocContext.builder()
            .accountId("1000000001")
            .tenantId("tenantA")
            .billType(BillTypeCode.WIRELESS)
            .reissue(false)
            .build();

    @Property(tries = 200)
    void processedSectorsPlusErrorsShouldEqualInputSectors(
            @ForAll("sectorDataLists") List<SectorData> sectorDataList) {

        // 모든 섹터를 성공적으로 처리하는 DEFAULT 프로세서
        SectorProcessor defaultProcessor = new SectorProcessor() {
            @Override
            public String getSectorId() { return "DEFAULT"; }

            @Override
            public ProcessedSector process(SectorData sd, BillDocContext ctx) {
                return ProcessedSector.builder()
                        .sectorId(sd.getSectorId())
                        .sectorName(sd.getSectorId())
                        .content(sd.getContent())
                        .build();
            }
        };

        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("DEFAULT", defaultProcessor);

        BillDocAssembler assembler = new BillDocAssembler(processorMap);
        BillDocument result = assembler.assemble(BillTypeCode.WIRELESS, sectorDataList, context);

        // 성공 섹터 + 오류 섹터 = 입력 섹터
        assertThat(result.getSectors().size() + result.getErrors().size())
                .isEqualTo(sectorDataList.size());
    }

    @Property(tries = 100)
    void allSectorsShouldBeProcessedEvenWithMixedFailures(
            @ForAll("sectorDataLists") List<SectorData> sectorDataList) {

        // S002만 실패하는 프로세서 구성
        SectorProcessor failingS002 = new SectorProcessor() {
            @Override
            public String getSectorId() { return "S002"; }

            @Override
            public ProcessedSector process(SectorData sd, BillDocContext ctx) {
                throw new RuntimeException("S002 처리 실패");
            }
        };

        SectorProcessor defaultProcessor = new SectorProcessor() {
            @Override
            public String getSectorId() { return "DEFAULT"; }

            @Override
            public ProcessedSector process(SectorData sd, BillDocContext ctx) {
                return ProcessedSector.builder()
                        .sectorId(sd.getSectorId())
                        .sectorName(sd.getSectorId())
                        .content(sd.getContent())
                        .build();
            }
        };

        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("S002", failingS002);
        processorMap.put("DEFAULT", defaultProcessor);

        BillDocAssembler assembler = new BillDocAssembler(processorMap);
        BillDocument result = assembler.assemble(BillTypeCode.WIRELESS, sectorDataList, context);

        // 전체 = 성공 + 실패
        assertThat(result.getSectors().size() + result.getErrors().size())
                .isEqualTo(sectorDataList.size());

        // S002 섹터 수만큼 오류가 있어야 함
        long s002Count = sectorDataList.stream()
                .filter(sd -> "S002".equals(sd.getSectorId())).count();
        assertThat(result.getErrors().stream()
                .filter(e -> "S002".equals(e.getSectorId())).count())
                .isEqualTo(s002Count);
    }

    @Provide
    Arbitrary<List<SectorData>> sectorDataLists() {
        Arbitrary<String> sectorIds = Arbitraries.of(
                "S001", "S002", "S003", "S004", "S005");

        return sectorIds.map(id -> SectorData.builder()
                        .sectorId(id)
                        .tenantId("tenantA")
                        .billType(BillTypeCode.WIRELESS)
                        .content(Map.of("key", "value"))
                        .build())
                .list().ofMinSize(0).ofMaxSize(15);
    }
}
