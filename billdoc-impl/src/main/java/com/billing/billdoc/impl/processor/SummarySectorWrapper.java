package com.billing.billdoc.impl.processor;

import com.billing.billdoc.api.dto.SectorData;

import java.util.Map;

/**
 * S001 요약 섹터 전용 타입 래퍼 클래스.
 * <p>
 * {@code SectorData}의 {@code Map<String, Object>} content를 감싸서
 * 타입 안전한 getter 접근을 제공한다.
 * JSON 스키마에 새 필드가 추가되어도 래퍼에 메서드를 추가하지 않으면
 * {@code sectorData.get("newField", String.class)}로 접근 가능하다.
 */
public class SummarySectorWrapper {

    private final Map<String, Object> content;

    public SummarySectorWrapper(SectorData sectorData) {
        this.content = sectorData.getContent();
    }

    /**
     * 청구계정 ID를 반환한다.
     *
     * @return 청구계정 ID (없으면 null)
     */
    public String getAccountId() {
        Object value = content.get("accountId");
        return value != null ? (String) value : null;
    }

    /**
     * 계약 건수를 반환한다.
     *
     * @return 계약 건수 (없으면 0)
     */
    public Integer getContractCount() {
        Object value = content.getOrDefault("contractCount", 0);
        return ((Number) value).intValue();
    }

    /**
     * 청구 금액을 반환한다.
     *
     * @return 청구 금액 (없으면 0L)
     */
    public Long getBilledAmount() {
        Object value = content.getOrDefault("billedAmount", 0L);
        return ((Number) value).longValue();
    }

    /**
     * 미납 금액을 반환한다.
     *
     * @return 미납 금액 (없으면 0L)
     */
    public Long getUnpaidAmount() {
        Object value = content.getOrDefault("unpaidAmount", 0L);
        return ((Number) value).longValue();
    }
}
