package com.billing.billdoc.impl;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.BillDocRequest;
import com.billing.billdoc.api.dto.BillDocResponse;
import com.billing.billdoc.api.dto.BillDocument;
import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.Contract;
import com.billing.billdoc.api.dto.ContractType;
import com.billing.billdoc.api.dto.ProcessedSector;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.api.dto.SectorLayoutMeta;
import com.billing.billdoc.impl.assembler.BillDocAssembler;
import com.billing.billdoc.impl.cache.ReferenceDataCache;
import com.billing.billdoc.impl.json.SectorJsonParser;
import com.billing.billdoc.impl.mapper.SectorDataMapper;
import com.billing.billdoc.impl.mapper.SectorDataRow;
import com.billing.billdoc.impl.mapper.SectorLayoutMapper;
import com.billing.billdoc.impl.resolver.BillTypeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillDocServiceImplTest {

    @Mock private BillTypeResolver billTypeResolver;
    @Mock private BillDocAssembler assembler;
    @Mock private SectorDataMapper sectorDataMapper;
    @Mock private SectorLayoutMapper sectorLayoutMapper;
    @Mock private SectorJsonParser sectorJsonParser;
    @Mock private ReferenceDataCache referenceDataCache;

    @InjectMocks
    private BillDocServiceImpl service;

    @BeforeEach
    void setUp() throws Exception {
        Field chunkSizeField = BillDocServiceImpl.class.getDeclaredField("chunkSize");
        chunkSizeField.setAccessible(true);
        chunkSizeField.set(service, 2);
    }

    private BillDocRequest createRequest(String accountId, boolean reissue) {
        return BillDocRequest.builder()
                .billYm("202507")
                .billAccountId(accountId)
                .tenantId("tenantA")
                .reissue(reissue)
                .contracts(List.of(
                        Contract.builder().type(ContractType.WIRELESS).build()))
                .build();
    }

    private SectorDataRow createRow(String accountId, String sectorId) {
        SectorDataRow row = new SectorDataRow();
        row.setBillAccountId(accountId);
        row.setTenantId("tenantA");
        row.setBillTypeCd("WIRELESS");
        row.setSectorId(sectorId);
        row.setBillYm("202507");
        row.setContent("{\"key\":\"value\"}");
        return row;
    }

    @Test
    @DisplayName("generateBillDoc: 단건 청구서 발행 흐름을 올바르게 수행한다")
    void generateBillDoc_singleBillFlow() {
        BillDocRequest request = createRequest("1000000001", false);

        when(billTypeResolver.resolve(request.getContracts()))
                .thenReturn(BillTypeCode.WIRELESS);
        when(sectorDataMapper.selectByAccountId("202507", "tenantA", "1000000001"))
                .thenReturn(List.of(createRow("1000000001", "S001")));
        when(sectorJsonParser.parse("{\"key\":\"value\"}", "S001", "1000000001"))
                .thenReturn(Map.of("key", "value"));
        when(sectorLayoutMapper.selectLayouts("tenantA", "WIRELESS"))
                .thenReturn(List.of(SectorLayoutMeta.builder()
                        .sectorId("S001").sectorName("요약").displayOrder(1).build()));
        when(assembler.assemble(eq(BillTypeCode.WIRELESS), anyList(), any(BillDocContext.class)))
                .thenReturn(BillDocument.builder()
                        .billType(BillTypeCode.WIRELESS)
                        .sectors(List.of(ProcessedSector.builder()
                                .sectorId("S001").sectorName("요약").content(Map.of("key", "value")).build()))
                        .errors(List.of())
                        .build());

        BillDocResponse response = service.generateBillDoc(request);

        assertThat(response.getBillingAccountId()).isEqualTo("1000000001");
        assertThat(response.getBillType()).isEqualTo(BillTypeCode.WIRELESS);
        assertThat(response.getState()).isEqualTo("issued");
        assertThat(response.getBillNo()).isEqualTo("202507-1000000001");
        assertThat(response.getId()).isNotBlank();
        assertThat(response.getHref()).startsWith("/billdoc/v1/customerBill/");
        assertThat(response.getSectors()).hasSize(1);
    }

    @Test
    @DisplayName("generateBillDoc: 재발행 시 state가 reissued로 설정된다")
    void generateBillDoc_reissueState() {
        BillDocRequest request = createRequest("1000000001", true);

        when(billTypeResolver.resolve(request.getContracts()))
                .thenReturn(BillTypeCode.WIRELESS);
        when(sectorDataMapper.selectByAccountId("202507", "tenantA", "1000000001"))
                .thenReturn(List.of());
        when(sectorLayoutMapper.selectLayouts("tenantA", "WIRELESS"))
                .thenReturn(List.of());
        when(assembler.assemble(eq(BillTypeCode.WIRELESS), anyList(), any(BillDocContext.class)))
                .thenReturn(BillDocument.builder()
                        .billType(BillTypeCode.WIRELESS)
                        .sectors(List.of())
                        .errors(List.of())
                        .build());

        BillDocResponse response = service.generateBillDoc(request);

        assertThat(response.getState()).isEqualTo("reissued");
    }

    @Test
    @DisplayName("generateBillDoc: 컨텍스트에 layoutMetaMap이 올바르게 구성된다")
    void generateBillDoc_contextHasLayoutMetaMap() {
        BillDocRequest request = createRequest("1000000001", false);

        when(billTypeResolver.resolve(request.getContracts()))
                .thenReturn(BillTypeCode.WIRELESS);
        when(sectorDataMapper.selectByAccountId("202507", "tenantA", "1000000001"))
                .thenReturn(List.of());
        when(sectorLayoutMapper.selectLayouts("tenantA", "WIRELESS"))
                .thenReturn(List.of(
                        SectorLayoutMeta.builder().sectorId("S001").sectorName("요약").displayOrder(1).build(),
                        SectorLayoutMeta.builder().sectorId("S002").sectorName("상세").displayOrder(2).build()));
        when(assembler.assemble(eq(BillTypeCode.WIRELESS), anyList(), any(BillDocContext.class)))
                .thenReturn(BillDocument.builder()
                        .billType(BillTypeCode.WIRELESS).sectors(List.of()).errors(List.of()).build());

        service.generateBillDoc(request);

        ArgumentCaptor<BillDocContext> contextCaptor = ArgumentCaptor.forClass(BillDocContext.class);
        verify(assembler).assemble(eq(BillTypeCode.WIRELESS), anyList(), contextCaptor.capture());

        BillDocContext capturedContext = contextCaptor.getValue();
        assertThat(capturedContext.getAccountId()).isEqualTo("1000000001");
        assertThat(capturedContext.getTenantId()).isEqualTo("tenantA");
        assertThat(capturedContext.getBillType()).isEqualTo(BillTypeCode.WIRELESS);
        assertThat(capturedContext.getLayoutMetaMap()).containsKeys("S001", "S002");
    }

    @Test
    @DisplayName("generateBillDocs: 다건 요청을 chunk 단위로 처리한다")
    void generateBillDocs_processesInChunks() {
        // chunkSize=2, 3건 요청 → 2개 chunk로 분할
        List<BillDocRequest> requests = List.of(
                createRequest("ACC001", false),
                createRequest("ACC002", false),
                createRequest("ACC003", false));

        when(billTypeResolver.resolve(any())).thenReturn(BillTypeCode.WIRELESS);
        when(sectorDataMapper.selectByAccountId(any(), any(), any())).thenReturn(List.of());
        when(sectorLayoutMapper.selectLayouts(any(), any())).thenReturn(List.of());
        when(assembler.assemble(any(), anyList(), any()))
                .thenReturn(BillDocument.builder()
                        .billType(BillTypeCode.WIRELESS).sectors(List.of()).errors(List.of()).build());

        List<BillDocResponse> responses = service.generateBillDocs(requests);

        assertThat(responses).hasSize(3);
    }

    @Test
    @DisplayName("generateBillDocs: 개별 청구서 발행 실패 시 나머지는 계속 처리한다")
    void generateBillDocs_continuesOnIndividualFailure() {
        List<BillDocRequest> requests = List.of(
                createRequest("ACC001", false),
                createRequest("ACC002", false));

        // ACC001은 실패, ACC002는 성공
        when(billTypeResolver.resolve(any()))
                .thenThrow(new IllegalStateException("결정 불가"))
                .thenReturn(BillTypeCode.WIRELESS);
        when(sectorDataMapper.selectByAccountId(any(), any(), eq("ACC002")))
                .thenReturn(List.of());
        when(sectorLayoutMapper.selectLayouts(any(), any())).thenReturn(List.of());
        when(assembler.assemble(any(), anyList(), any()))
                .thenReturn(BillDocument.builder()
                        .billType(BillTypeCode.WIRELESS).sectors(List.of()).errors(List.of()).build());

        List<BillDocResponse> responses = service.generateBillDocs(requests);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getBillingAccountId()).isEqualTo("ACC002");
    }
}
