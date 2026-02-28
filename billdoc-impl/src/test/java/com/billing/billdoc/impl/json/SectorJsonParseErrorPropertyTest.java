package com.billing.billdoc.impl.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.jqwik.api.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Property 4: 유효하지 않은 JSON 파싱 시 오류 메시지에 sector_id, 청구계정ID 포함.
 */
class SectorJsonParseErrorPropertyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SectorJsonParser parser = new SectorJsonParser(objectMapper);

    @Property(tries = 100)
    void invalidJsonShouldThrowWithSectorIdAndAccountId(
            @ForAll("invalidJsonStrings") String invalidJson,
            @ForAll("sectorIds") String sectorId,
            @ForAll("accountIds") String accountId) {

        SectorParseException ex = catchThrowableOfType(
                () -> parser.parse(invalidJson, sectorId, accountId),
                SectorParseException.class);

        assertThat(ex).isNotNull();
        assertThat(ex.getMessage()).contains(sectorId);
        assertThat(ex.getMessage()).contains(accountId);
    }

    @Provide
    Arbitrary<String> invalidJsonStrings() {
        return Arbitraries.oneOf(
                // 구조적으로 깨진 JSON
                Arbitraries.of(
                        "{invalid", "{\"key\":}", "[broken", "{\"a\": undefined}",
                        "{'single': 'quotes'}", "{\"unclosed\": \"value",
                        "{,}", "{\"a\":,\"b\":1}", "{{nested}}"
                ),
                // 랜덤 문자열 (JSON 오브젝트로 파싱 불가능한 것만)
                Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(30)
        );
    }

    @Provide
    Arbitrary<String> sectorIds() {
        return Arbitraries.of("S001", "S002", "S003", "S010", "S099");
    }

    @Provide
    Arbitrary<String> accountIds() {
        return Arbitraries.longs().between(1000000000L, 9999999999L)
                .map(String::valueOf);
    }
}
