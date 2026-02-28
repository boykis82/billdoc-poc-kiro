package com.billing.billdoc.impl.json;

import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.SectorData;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.jqwik.api.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 5: 동적 콘텐츠 영역의 필드 유연성.
 * 임의의 키-값 쌍에 대해 파싱 후 모든 키 접근 가능하고,
 * 새 키 추가 시 기존 키에 영향이 없음을 검증한다.
 */
class SectorDynamicContentPropertyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SectorJsonParser parser = new SectorJsonParser(objectMapper);
    private final SectorJsonSerializer serializer = new SectorJsonSerializer(objectMapper);

    @Property(tries = 100)
    void allKeysShouldBeAccessibleAfterParsing(
            @ForAll("stringMaps") Map<String, String> original) {

        String json = serializer.serialize(new HashMap<>(original));
        Map<String, Object> parsed = parser.parse(json, "S001", "ACC001");

        SectorData sectorData = SectorData.builder()
                .sectorId("S001")
                .tenantId("tenantA")
                .billType(BillTypeCode.WIRELESS)
                .content(parsed)
                .build();

        for (Map.Entry<String, String> entry : original.entrySet()) {
            assertThat(sectorData.get(entry.getKey(), String.class))
                    .isEqualTo(entry.getValue());
        }
    }

    @Property(tries = 100)
    void addingNewKeyShouldNotAffectExistingKeys(
            @ForAll("stringMaps") Map<String, String> original,
            @ForAll("newKey") String newKey,
            @ForAll("newValue") String newValue) {

        Assume.that(!original.containsKey(newKey));

        Map<String, Object> content = new HashMap<>(original);
        SectorData sectorData = SectorData.builder()
                .sectorId("S001")
                .tenantId("tenantA")
                .billType(BillTypeCode.WIRELESS)
                .content(content)
                .build();

        // 기존 키 값 스냅샷
        Map<String, String> snapshot = new HashMap<>();
        for (String key : original.keySet()) {
            snapshot.put(key, sectorData.get(key, String.class));
        }

        // 새 키 추가
        content.put(newKey, newValue);

        // 기존 키 값이 변경되지 않았는지 검증
        for (Map.Entry<String, String> entry : snapshot.entrySet()) {
            assertThat(sectorData.get(entry.getKey(), String.class))
                    .isEqualTo(entry.getValue());
        }

        // 새 키도 접근 가능한지 검증
        assertThat(sectorData.get(newKey, String.class)).isEqualTo(newValue);
    }

    @Property(tries = 100)
    void contentKeySetShouldMatchOriginalKeys(
            @ForAll("stringMaps") Map<String, String> original) {

        String json = serializer.serialize(new HashMap<>(original));
        Map<String, Object> parsed = parser.parse(json, "S001", "ACC001");

        Set<String> expectedKeys = original.keySet();
        assertThat(parsed.keySet()).isEqualTo(expectedKeys);
    }

    @Provide
    Arbitrary<Map<String, String>> stringMaps() {
        Arbitrary<String> keys = Arbitraries.strings()
                .alpha().ofMinLength(1).ofMaxLength(15);
        Arbitrary<String> values = Arbitraries.strings()
                .ofMaxLength(30);
        return Arbitraries.maps(keys, values)
                .ofMinSize(1).ofMaxSize(10);
    }

    @Provide
    Arbitrary<String> newKey() {
        return Arbitraries.strings().alpha()
                .ofMinLength(16).ofMaxLength(20);
    }

    @Provide
    Arbitrary<String> newValue() {
        return Arbitraries.strings().ofMaxLength(20);
    }
}
