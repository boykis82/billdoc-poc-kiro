package com.billing.billdoc.api.dto;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 섹터 데이터 DTO.
 * 공통 필드(sectorId, tenantId, billType)와 동적 콘텐츠 영역(Map)으로 구성된다.
 * JSON 스키마 변경 시 Java 클래스 변경 없이 동적 콘텐츠 영역에서 키 기반으로 접근할 수 있다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SectorData {

    /** 섹터 ID */
    private String sectorId;

    /** 테넌트 ID */
    private String tenantId;

    /** 청구서 유형 */
    private BillTypeCode billType;

    /** 동적 콘텐츠 영역 */
    private Map<String, Object> content;

    /**
     * 타입 안전 접근 헬퍼 메서드.
     * content Map에서 키로 값을 조회하고 요청된 타입으로 캐스팅한다.
     *
     * @param key  조회할 키
     * @param type 기대하는 반환 타입
     * @param <T>  반환 타입
     * @return 해당 키의 값 (없으면 null)
     * @throws ClassCastException 실제 타입이 기대 타입과 일치하지 않을 경우
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> type) {
        Object value = content.get(key);
        if (value == null) {
            return null;
        }
        if (type.isInstance(value)) {
            return type.cast(value);
        }
        throw new ClassCastException(
                "섹터[%s] 키[%s]: 기대 타입=%s, 실제 타입=%s".formatted(
                        sectorId, key, type.getSimpleName(),
                        value.getClass().getSimpleName()));
    }
}
