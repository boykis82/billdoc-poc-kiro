package com.billing.billdoc.api.spi;

import com.billing.billdoc.api.dto.BillDocContext;
import com.billing.billdoc.api.dto.ProcessedSector;
import com.billing.billdoc.api.dto.SectorData;

/**
 * 섹터 프로세서 SPI (Service Provider Interface).
 * 개별 섹터의 데이터를 처리하는 플러그인 인터페이스로, OCP를 실현하는 핵심 확장 지점이다.
 * 새로운 섹터가 추가되면 이 인터페이스를 구현하는 프로세서를 등록하는 것만으로
 * 청구서 조립 메인 흐름 변경 없이 확장할 수 있다.
 */
public interface SectorProcessor {

    /**
     * 이 프로세서가 처리할 수 있는 sector_id를 반환한다.
     *
     * @return 처리 대상 sector_id
     */
    String getSectorId();

    /**
     * 섹터 데이터를 처리하여 인쇄용 결과를 생성한다.
     *
     * @param sectorData 원본 섹터 데이터
     * @param context    청구서 조립 컨텍스트
     * @return 처리된 섹터 결과
     */
    ProcessedSector process(SectorData sectorData, BillDocContext context);

    /**
     * 프로세서 우선순위를 반환한다.
     * 낮은 값일수록 먼저 실행된다.
     *
     * @return 우선순위 (기본값 0)
     */
    default int getOrder() {
        return 0;
    }
}
