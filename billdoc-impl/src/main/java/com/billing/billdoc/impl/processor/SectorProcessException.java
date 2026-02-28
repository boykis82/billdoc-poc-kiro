package com.billing.billdoc.impl.processor;

import lombok.Getter;

/**
 * 섹터 프로세서 처리 실패 시 발생하는 예외.
 * sector_id를 포함하여 어떤 섹터에서 오류가 발생했는지 추적할 수 있다.
 */
@Getter
public class SectorProcessException extends RuntimeException {

    /** 오류가 발생한 섹터 ID */
    private final String sectorId;

    public SectorProcessException(String sectorId, String message) {
        super(message);
        this.sectorId = sectorId;
    }

    public SectorProcessException(String sectorId, String message, Throwable cause) {
        super(message, cause);
        this.sectorId = sectorId;
    }
}
