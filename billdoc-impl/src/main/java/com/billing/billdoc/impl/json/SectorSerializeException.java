package com.billing.billdoc.impl.json;

/**
 * 섹터 데이터 JSON 직렬화 실패 시 발생하는 예외.
 */
public class SectorSerializeException extends RuntimeException {

    public SectorSerializeException(String message, Throwable cause) {
        super(message, cause);
    }
}
