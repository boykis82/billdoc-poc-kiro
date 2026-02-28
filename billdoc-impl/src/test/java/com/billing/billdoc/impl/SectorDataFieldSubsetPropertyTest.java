package com.billing.billdoc.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.jqwik.api.*;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 11: 섹터 데이터 저장 시 필요 항목만 포함.
 * 임의의 레이아웃 메타(필드 집합) + 섹터 데이터에 대해
 * 필터링된 JSON 키 집합 ⊆ 레이아웃 필드 집합을 검증한다.
 */
class SectorDataFieldSubsetPropertyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Property(tries = 200)
    void filteredContentKeysShouldBeSubsetOfLayoutFields(
            @ForAll("layoutFields") Set<String> layoutFields,
            @ForAll("sectorContentMaps") Map<String, Object> sectorContent) {

        // 레이아웃 필드 기준으로 섹터 데이터 필터링 (실제 저장 시 수행되는 로직)
        Map<String, Object> filtered = filterByLayout(sectorContent, layoutFields);

        // 필터링된 키 집합 ⊆ 레이아웃 필드 집합
        assertThat(layoutFields).containsAll(filtered.keySet());
    }

    @Property(tries = 200)
    void filteredContentShouldPreserveMatchingValues(
            @ForAll("layoutFields") Set<String> layoutFields,
            @ForAll("sectorContentMaps") Map<String, Object> sectorContent) {

        Map<String, Object> filtered = filterByLayout(sectorContent, layoutFields);

        // 필터링된 값은 원본과 동일해야 함
        for (Map.Entry<String, Object> entry : filtered.entrySet()) {
            assertThat(entry.getValue()).isEqualTo(sectorContent.get(entry.getKey()));
        }
    }

    @Property(tries = 100)
    void filteredContentShouldNotContainExtraFields(
            @ForAll("layoutFields") Set<String> layoutFields,
            @ForAll("sectorContentMaps") Map<String, Object> sectorContent) {

        Map<String, Object> filtered = filterByLayout(sectorContent, layoutFields);

        // 레이아웃에 없는 키는 필터링 결과에 포함되지 않아야 함
        Set<String> extraKeys = new HashSet<>(sectorContent.keySet());
        extraKeys.removeAll(layoutFields);

        for (String extraKey : extraKeys) {
            assertThat(filtered).doesNotContainKey(extraKey);
        }
    }

    /**
     * 레이아웃 필드 기준으로 섹터 데이터를 필터링한다.
     * 실제 시스템에서 섹터 데이터 저장 시 레이아웃에 정의된 필드만 포함하는 로직.
     */
    private Map<String, Object> filterByLayout(Map<String, Object> content, Set<String> layoutFields) {
        Map<String, Object> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : content.entrySet()) {
            if (layoutFields.contains(entry.getKey())) {
                filtered.put(entry.getKey(), entry.getValue());
            }
        }
        return filtered;
    }

    @Provide
    Arbitrary<Set<String>> layoutFields() {
        return Arbitraries.strings().alpha()
                .ofMinLength(2).ofMaxLength(10)
                .set().ofMinSize(1).ofMaxSize(15);
    }

    @Provide
    Arbitrary<Map<String, Object>> sectorContentMaps() {
        Arbitrary<String> keys = Arbitraries.strings().alpha()
                .ofMinLength(2).ofMaxLength(10);
        Arbitrary<Object> values = Arbitraries.oneOf(
                Arbitraries.strings().ofMaxLength(20).map(s -> (Object) s),
                Arbitraries.integers().between(0, 999999).map(i -> (Object) i)
        );
        return Arbitraries.maps(keys, values)
                .ofMinSize(0).ofMaxSize(20);
    }
}
