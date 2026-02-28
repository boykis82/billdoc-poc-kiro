package com.billing.billdoc.impl.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * JSON 문자열을 Map&lt;String, Object&gt;로 파싱한다.
 * 유효하지 않은 JSON인 경우 sector_id와 청구계정ID를 포함한 예외를 발생시킨다.
 */
@Component
@RequiredArgsConstructor
public class SectorJsonParser {

    private final ObjectMapper objectMapper;

    /**
     * JSON 문자열을 Map&lt;String, Object&gt;로 파싱한다.
     *
     * @param json      JSON 문자열
     * @param sectorId  섹터 ID
     * @param accountId 청구계정 ID
     * @return 파싱된 Map
     * @throws SectorParseException 유효하지 않은 JSON인 경우
     */
    public Map<String, Object> parse(String json, String sectorId, String accountId) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new SectorParseException(
                    "섹터 데이터 파싱 실패 [sectorId=%s, accountId=%s]: %s"
                            .formatted(sectorId, accountId, e.getMessage()), e);
        }
    }
}
