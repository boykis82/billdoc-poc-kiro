package com.billing.billdoc.impl;

import com.billing.billdoc.api.BillDocService;
import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.BillDocRequest;
import com.billing.billdoc.api.dto.BillDocResponse;
import com.billing.billdoc.api.dto.BillDocument;
import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.SectorData;
import com.billing.billdoc.api.dto.SectorLayoutMeta;
import com.billing.billdoc.impl.assembler.BillDocAssembler;
import com.billing.billdoc.impl.cache.ReferenceDataCache;
import com.billing.billdoc.impl.json.SectorJsonParser;
import com.billing.billdoc.impl.mapper.SectorDataMapper;
import com.billing.billdoc.impl.mapper.SectorDataRow;
import com.billing.billdoc.impl.mapper.SectorLayoutMapper;
import com.billing.billdoc.impl.resolver.BillTypeResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 청구서 생성 서비스 구현체.
 * <p>
 * 정기청구서 배치(generateBillDocs)와 재발행청구서 온라인(generateBillDoc) 모듈이
 * 동일한 API를 공유하여 로직 이원화를 방지한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillDocServiceImpl implements BillDocService {

    private final BillTypeResolver billTypeResolver;
    private final BillDocAssembler assembler;
    private final SectorDataMapper sectorDataMapper;
    private final SectorLayoutMapper sectorLayoutMapper;
    private final SectorJsonParser sectorJsonParser;
    private final ReferenceDataCache referenceDataCache;

    @Value("${billdoc.chunk-size:100}")
    private int chunkSize;

    @Override
    public BillDocResponse generateBillDoc(BillDocRequest request) {
        // 1. 청구서 유형 결정
        BillTypeCode billType = billTypeResolver.resolve(request.getContracts());

        // 2. 섹터 데이터 조회
        List<SectorDataRow> rows = sectorDataMapper.selectByAccountId(
                request.getBillYm(), request.getTenantId(), request.getBillAccountId());

        // 3. JSON 파싱 → SectorData 변환
        List<SectorData> sectorDataList = rows.stream()
                .map(this::convertToSectorData)
                .toList();

        // 4. 레이아웃 메타 조회
        List<SectorLayoutMeta> layouts = sectorLayoutMapper.selectLayouts(
                request.getTenantId(), billType.name());
        Map<String, SectorLayoutMeta> layoutMetaMap = buildLayoutMetaMap(layouts);

        // 5. 컨텍스트 구성
        BillDocContext context = BillDocContext.builder()
                .accountId(request.getBillAccountId())
                .tenantId(request.getTenantId())
                .billType(billType)
                .reissue(request.isReissue())
                .layoutMetaMap(layoutMetaMap)
                .build();

        // 6. 청구서 조립
        BillDocument document = assembler.assemble(billType, sectorDataList, context);

        // 7. 응답 변환
        return convertToResponse(document, request);
    }

    @Override
    public List<BillDocResponse> generateBillDocs(List<BillDocRequest> requests) {
        List<BillDocResponse> responses = new ArrayList<>();

        // chunk 단위로 분할하여 처리
        for (int i = 0; i < requests.size(); i += chunkSize) {
            int end = Math.min(i + chunkSize, requests.size());
            List<BillDocRequest> chunk = requests.subList(i, end);

            for (BillDocRequest request : chunk) {
                try {
                    responses.add(generateBillDoc(request));
                } catch (RuntimeException e) {
                    log.error("청구서 발행 실패 [accountId={}, tenantId={}]: {}",
                            request.getBillAccountId(), request.getTenantId(), e.getMessage(), e);
                }
            }
        }

        return responses;
    }

    /**
     * SectorDataRow → SectorData 변환.
     * DB에서 조회한 JSON 문자열을 파싱하여 SectorData 객체로 변환한다.
     */
    private SectorData convertToSectorData(SectorDataRow row) {
        Map<String, Object> content = sectorJsonParser.parse(
                row.getContent(), row.getSectorId(), row.getBillAccountId());

        return SectorData.builder()
                .sectorId(row.getSectorId())
                .tenantId(row.getTenantId())
                .billType(BillTypeCode.valueOf(row.getBillTypeCd()))
                .content(content)
                .build();
    }

    /**
     * BillDocument → BillDocResponse 변환.
     * TMF678 호환 응답 구조로 매핑한다.
     */
    private BillDocResponse convertToResponse(BillDocument document, BillDocRequest request) {
        String id = UUID.randomUUID().toString();

        return BillDocResponse.builder()
                .id(id)
                .href("/billdoc/v1/customerBill/" + id)
                .billNo(request.getBillYm() + "-" + request.getBillAccountId())
                .billingAccountId(request.getBillAccountId())
                .billDate(request.getBillYm())
                .billType(document.getBillType())
                .state(request.isReissue() ? "reissued" : "issued")
                .sectors(document.getSectors())
                .build();
    }

    /**
     * 레이아웃 메타 목록을 sectorId 기준 Map으로 변환한다.
     */
    private Map<String, SectorLayoutMeta> buildLayoutMetaMap(List<SectorLayoutMeta> layouts) {
        return layouts.stream()
                .collect(Collectors.toMap(
                        SectorLayoutMeta::getSectorId,
                        layout -> layout,
                        (existing, replacement) -> existing));
    }
}
