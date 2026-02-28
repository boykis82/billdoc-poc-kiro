package com.billing.billdoc.impl.cache;

import com.billing.billdoc.impl.mapper.ReferenceDataMapper;
import com.billing.billdoc.impl.mapper.ReferenceDataRow;
import net.jqwik.api.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Property 9: 기준정보 캐시 적재/조회 일관성.
 * 임의의 (category, code, name) 데이터 집합에 대해 loadAll 후 조회 일관성을 검증한다.
 */
class ReferenceDataCachePropertyTest {

    @Property(tries = 100)
    void loadAllThenGetShouldReturnConsistentData(
            @ForAll("referenceDataSets") List<ReferenceDataRow> rows) {

        // 동일 (category, code)에 대해 마지막 name이 최종값 (put 동작)
        Map<String, Map<String, String>> expected = new LinkedHashMap<>();
        for (ReferenceDataRow row : rows) {
            expected.computeIfAbsent(row.getCategory(), k -> new LinkedHashMap<>())
                    .put(row.getCode(), row.getName());
        }

        ReferenceDataMapper mapper = mock(ReferenceDataMapper.class);
        when(mapper.selectAll()).thenReturn(rows);

        ReferenceDataCache cache = new ReferenceDataCache(mapper);
        cache.loadAll();

        // loadAll 후 모든 (category, code) 조합의 최종값이 조회 가능한지 검증
        for (var catEntry : expected.entrySet()) {
            for (var codeEntry : catEntry.getValue().entrySet()) {
                assertThat(cache.getReferenceData(catEntry.getKey(), codeEntry.getKey()))
                        .isEqualTo(codeEntry.getValue());
            }
        }

        verify(mapper, times(1)).selectAll();
        verify(mapper, never()).selectByKey(anyString(), anyString());
    }

    @Property(tries = 50)
    void clearShouldInvalidateCache(
            @ForAll("referenceDataSets") List<ReferenceDataRow> rows) {

        Assume.that(!rows.isEmpty());

        ReferenceDataMapper mapper = mock(ReferenceDataMapper.class);
        when(mapper.selectAll()).thenReturn(rows);
        when(mapper.selectByKey(anyString(), anyString())).thenReturn(null);

        ReferenceDataCache cache = new ReferenceDataCache(mapper);
        cache.loadAll();
        cache.clear();

        // clear 후 조회 시 DB 단건 조회가 발생해야 함
        ReferenceDataRow first = rows.get(0);
        cache.getReferenceData(first.getCategory(), first.getCode());
        verify(mapper).selectByKey(first.getCategory(), first.getCode());
    }

    @Property(tries = 50)
    void cacheMissShouldQueryDbAndCache(
            @ForAll("categories") String category,
            @ForAll("codes") String code) {

        ReferenceDataMapper mapper = mock(ReferenceDataMapper.class);
        when(mapper.selectAll()).thenReturn(List.of());
        when(mapper.selectByKey(category, code)).thenReturn("조회결과");

        ReferenceDataCache cache = new ReferenceDataCache(mapper);

        // 첫 조회: DB 단건 조회
        String result1 = cache.getReferenceData(category, code);
        assertThat(result1).isEqualTo("조회결과");

        // 두 번째 조회: 캐시 히트 (DB 조회 추가 없음)
        String result2 = cache.getReferenceData(category, code);
        assertThat(result2).isEqualTo("조회결과");

        verify(mapper, times(1)).selectByKey(category, code);
    }

    @Provide
    Arbitrary<List<ReferenceDataRow>> referenceDataSets() {
        return Combinators.combine(
                Arbitraries.of("BILL_ITEM", "CHARGE_TYPE", "DISCOUNT_TYPE", "TAX_TYPE"),
                Arbitraries.strings().alpha().ofMinLength(2).ofMaxLength(6),
                Arbitraries.strings().alpha().ofMinLength(2).ofMaxLength(15)
        ).as((cat, code, name) -> {
            ReferenceDataRow row = new ReferenceDataRow();
            row.setCategory(cat);
            row.setCode(code);
            row.setName(name);
            return row;
        }).list().ofMinSize(1).ofMaxSize(20);
    }

    @Provide
    Arbitrary<String> categories() {
        return Arbitraries.of("BILL_ITEM", "CHARGE_TYPE", "DISCOUNT_TYPE");
    }

    @Provide
    Arbitrary<String> codes() {
        return Arbitraries.strings().alpha().ofMinLength(2).ofMaxLength(6);
    }
}
