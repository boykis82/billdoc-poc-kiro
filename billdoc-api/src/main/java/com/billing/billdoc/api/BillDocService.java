package com.billing.billdoc.api;

import java.util.List;

import com.billing.billdoc.api.dto.BillDocRequest;
import com.billing.billdoc.api.dto.BillDocResponse;

/**
 * 청구서 생성 서비스 인터페이스.
 * 정기청구서 배치 모듈과 재발행청구서 온라인 모듈이 공통으로 사용한다.
 * billdoc-api 모듈에 정의되어 외부 모듈이 의존하는 유일한 진입점이다.
 */
public interface BillDocService {

    /**
     * 단건 청구서 발행 (재발행청구서 온라인용).
     *
     * @param request 청구서 발행 요청
     * @return 청구서 발행 응답 (TMF678 호환)
     */
    BillDocResponse generateBillDoc(BillDocRequest request);

    /**
     * 다건 청구서 발행 (정기청구서 배치용).
     * chunk 단위로 청구계정ID 목록을 받아 일괄 처리한다.
     *
     * @param requests 청구서 발행 요청 목록
     * @return 청구서 발행 응답 목록
     */
    List<BillDocResponse> generateBillDocs(List<BillDocRequest> requests);
}
