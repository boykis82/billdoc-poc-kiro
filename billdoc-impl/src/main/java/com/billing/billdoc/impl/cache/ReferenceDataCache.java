package com.billing.billdoc.impl.cache;

import com.billing.billdoc.impl.mapper.ReferenceDataMapper;
import com.billing.billdoc.impl.mapper.ReferenceDataRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 기준정보 인메모리 캐시.
 * <p>
 * 정기청구서 배치 시작 시 {@link #loadAll()}로 모든 기준정보를 일괄 적재하고,
 * OLTP 재발행 시에는 캐시 미스 발생 시 DB 단건 조회 후 적재한다.
 * 별도 캐시 무효화 정책은 적용하지 않는다.
 */
@Component
@RequiredArgsConstructor
public class ReferenceDataCache {

    private final Map<String, Map<String, String>> cache = new ConcurrentHashMap<>();
    private final ReferenceDataMapper referenceDataMapper;

    /**
     * 정기청구서 배치 시작 시 호출. 모든 기준정보를 일괄 적재한다.
     */
    public void loadAll() {
        List<ReferenceDataRow> rows = referenceDataMapper.selectAll();
        rows.forEach(row ->
                cache.computeIfAbsent(row.getCategory(), k -> new ConcurrentHashMap<>())
                        .put(row.getCode(), row.getName())
        );
    }

    /**
     * 기준정보 조회. 캐시에 없으면 DB에서 단건 조회 후 캐시에 적재한다.
     * (OLTP 재발행 시 캐시 미스 대응)
     *
     * @param category 기준정보 분류
     * @param code     코드
     * @return 명칭 (없으면 null)
     */
    public String getReferenceData(String category, String code) {
        return cache.computeIfAbsent(category, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(code, k ->
                        referenceDataMapper.selectByKey(category, code));
    }

    /**
     * 캐시 초기화.
     */
    public void clear() {
        cache.clear();
    }
}
