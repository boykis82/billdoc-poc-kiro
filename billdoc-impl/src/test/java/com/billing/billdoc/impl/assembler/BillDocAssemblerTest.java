package com.billing.billdoc.impl.assembler;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.BillDocument;
import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.ProcessedSector;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.api.spi.SectorProcessor;
import com.billing.billdoc.impl.processor.SectorProcessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BillDocAssemblerTest {

    private final BillDocContext context = BillDocContext.builder()
            .accountId("1000000001")
            .tenantId("tenantA")
            .billType(BillTypeCode.WIRELESS)
            .reissue(false)
            .build();

    private static SectorProcessor stubProcessor(String sectorId) {
        return new SectorProcessor() {
            @Override
            public String getSectorId() {
                return sectorId;
            }

            @Override
            public ProcessedSector process(SectorData sectorData, BillDocContext context) {
                return ProcessedSector.builder()
                        .sectorId(sectorData.getSectorId())
                        .sectorName(sectorId + "_processed")
                        .content(sectorData.getContent())
                        .build();
            }
        };
    }

    private static SectorProcessor failingProcessor(String sectorId) {
        return new SectorProcessor() {
            @Override
            public String getSectorId() {
                return sectorId;
            }

            @Override
            public ProcessedSector process(SectorData sectorData, BillDocContext context) {
                throw new SectorProcessException(sectorId, "처리 실패: " + sectorId);
            }
        };
    }

    @Test
    @DisplayName("등록된 프로세서가 있으면 해당 프로세서로 처리한다")
    void registeredProcessorHandlesSector() {
        SectorProcessor s001Processor = stubProcessor("S001");
        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("S001", s001Processor);
        processorMap.put("DEFAULT", stubProcessor("DEFAULT"));

        BillDocAssembler assembler = new BillDocAssembler(processorMap);

        List<SectorData> sectorDataList = List.of(
                SectorData.builder().sectorId("S001").content(Map.of("key", "value")).build()
        );

        BillDocument result = assembler.assemble(BillTypeCode.WIRELESS, sectorDataList, context);

        assertThat(result.getSectors()).hasSize(1);
        assertThat(result.getSectors().get(0).getSectorId()).isEqualTo("S001");
        assertThat(result.getSectors().get(0).getSectorName()).isEqualTo("S001_processed");
        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("미등록 섹터는 DEFAULT 프로세서로 폴백 처리한다")
    void unregisteredSectorFallsBackToDefault() {
        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("DEFAULT", stubProcessor("DEFAULT"));

        BillDocAssembler assembler = new BillDocAssembler(processorMap);

        List<SectorData> sectorDataList = List.of(
                SectorData.builder().sectorId("S999").content(Map.of("a", "b")).build()
        );

        BillDocument result = assembler.assemble(BillTypeCode.WIRELESS, sectorDataList, context);

        assertThat(result.getSectors()).hasSize(1);
        assertThat(result.getSectors().get(0).getSectorId()).isEqualTo("S999");
        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("SectorProcessException 발생 시 해당 섹터를 스킵하고 오류를 수집한다")
    void sectorProcessExceptionSkipsAndCollectsError() {
        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("S001", stubProcessor("S001"));
        processorMap.put("S002", failingProcessor("S002"));
        processorMap.put("DEFAULT", stubProcessor("DEFAULT"));

        BillDocAssembler assembler = new BillDocAssembler(processorMap);

        List<SectorData> sectorDataList = List.of(
                SectorData.builder().sectorId("S001").content(Map.of("k", "v")).build(),
                SectorData.builder().sectorId("S002").content(Map.of("k", "v")).build(),
                SectorData.builder().sectorId("S003").content(Map.of("k", "v")).build()
        );

        BillDocument result = assembler.assemble(BillTypeCode.WIRELESS, sectorDataList, context);

        assertThat(result.getSectors()).hasSize(2);
        assertThat(result.getSectors().get(0).getSectorId()).isEqualTo("S001");
        assertThat(result.getSectors().get(1).getSectorId()).isEqualTo("S003");
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0).getSectorId()).isEqualTo("S002");
        assertThat(result.getErrors().get(0).getMessage()).contains("처리 실패");
    }

    @Test
    @DisplayName("RuntimeException 발생 시에도 해당 섹터를 스킵하고 오류를 수집한다")
    void runtimeExceptionSkipsAndCollectsError() {
        SectorProcessor throwingProcessor = new SectorProcessor() {
            @Override
            public String getSectorId() {
                return "S001";
            }

            @Override
            public ProcessedSector process(SectorData sectorData, BillDocContext context) {
                throw new RuntimeException("예기치 않은 오류");
            }
        };

        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("S001", throwingProcessor);
        processorMap.put("DEFAULT", stubProcessor("DEFAULT"));

        BillDocAssembler assembler = new BillDocAssembler(processorMap);

        List<SectorData> sectorDataList = List.of(
                SectorData.builder().sectorId("S001").content(Map.of("k", "v")).build()
        );

        BillDocument result = assembler.assemble(BillTypeCode.WIRELESS, sectorDataList, context);

        assertThat(result.getSectors()).isEmpty();
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0).getSectorId()).isEqualTo("S001");
    }

    @Test
    @DisplayName("빈 섹터 데이터 목록이면 빈 결과를 반환한다")
    void emptySectorDataListReturnsEmptyResult() {
        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("DEFAULT", stubProcessor("DEFAULT"));

        BillDocAssembler assembler = new BillDocAssembler(processorMap);

        BillDocument result = assembler.assemble(BillTypeCode.WIRELESS, List.of(), context);

        assertThat(result.getBillType()).isEqualTo(BillTypeCode.WIRELESS);
        assertThat(result.getSectors()).isEmpty();
        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("여러 섹터를 순서대로 처리하고 billType을 올바르게 설정한다")
    void multipleSectorsProcessedInOrderWithCorrectBillType() {
        Map<String, SectorProcessor> processorMap = new HashMap<>();
        processorMap.put("S001", stubProcessor("S001"));
        processorMap.put("S002", stubProcessor("S002"));
        processorMap.put("DEFAULT", stubProcessor("DEFAULT"));

        BillDocAssembler assembler = new BillDocAssembler(processorMap);

        List<SectorData> sectorDataList = List.of(
                SectorData.builder().sectorId("S001").content(Map.of("a", "1")).build(),
                SectorData.builder().sectorId("S002").content(Map.of("b", "2")).build()
        );

        BillDocument result = assembler.assemble(BillTypeCode.INTEGRATED, sectorDataList, context);

        assertThat(result.getBillType()).isEqualTo(BillTypeCode.INTEGRATED);
        assertThat(result.getSectors()).hasSize(2);
        assertThat(result.getSectors().get(0).getSectorId()).isEqualTo("S001");
        assertThat(result.getSectors().get(1).getSectorId()).isEqualTo("S002");
        assertThat(result.getErrors()).isEmpty();
    }
}
