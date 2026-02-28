package com.billing.billdoc.impl.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.jqwik.api.*;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 3: JSON 파싱/직렬화 라운드트립.
 * 임의의 유효한 Map에 대해 serialize → parse 라운드트립이 원본과 동일함을 검증한다.
 */
class SectorJsonRoundTripPropertyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SectorJsonParser parser = new SectorJsonParser(objectMapper);
    private final SectorJsonSerializer serializer = new SectorJsonSerializer(objectMapper);

    @Property(tries = 100)
    void serializeThenParseShouldReturnOriginal(
            @ForAll("jsonCompatibleMaps") Map<String, Object> original) {
        String json = serializer.serialize(original);
        Map<String, Object> parsed = parser.parse(json, "TEST", "ACC001");

        assertThat(parsed).isEqualTo(original);
    }

    @Property(tries = 100)
    void parseThenSerializeThenParseShouldBeIdempotent(
            @ForAll("jsonCompatibleMaps") Map<String, Object> original) {
        String json1 = serializer.serialize(original);
        Map<String, Object> parsed1 = parser.parse(json1, "TEST", "ACC001");
        String json2 = serializer.serialize(parsed1);
        Map<String, Object> parsed2 = parser.parse(json2, "TEST", "ACC001");

        assertThat(parsed2).isEqualTo(parsed1);
    }

    /**
     * Jackson 라운드트립에 안전한 타입만 생성한다.
     * - Jackson은 정수를 Integer로, 소수를 Double로 역직렬화하므로
     *   Long 대신 Integer만 사용하고, Double의 NaN/Infinity를 제외한다.
     */
    @Provide
    Arbitrary<Map<String, Object>> jsonCompatibleMaps() {
        Arbitrary<String> keys = Arbitraries.strings()
                .alpha().ofMinLength(1).ofMaxLength(20);

        Arbitrary<Object> values = Arbitraries.oneOf(
                Arbitraries.strings().ofMaxLength(50).map(s -> (Object) s),
                Arbitraries.integers().between(-999999, 999999).map(i -> (Object) i),
                Arbitraries.doubles().between(-9999.0, 9999.0)
                        .filter(d -> !d.isNaN() && !d.isInfinite()).map(d -> (Object) d),
                Arbitraries.of(true, false).map(b -> (Object) b)
        );

        return Arbitraries.maps(keys, values)
                .ofMinSize(0).ofMaxSize(15);
    }
}
