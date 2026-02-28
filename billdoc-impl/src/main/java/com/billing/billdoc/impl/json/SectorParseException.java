package com.billing.billdoc.impl.json;

/**
 * 섹터 데이터 JSON 파싱 실패 시 발생하는 예외.
 * sector_id와 청구계정ID를 포함한 오류 메시지를 제공한다.
 */
public class SectorParseException extends RuntimeException {

    public SectorParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
