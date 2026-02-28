package com.billing.billdoc.impl.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Map&lt;String, Object&gt;를 JSON 문자열로 직렬화한다.
 */
@Component
@RequiredArgsConstructor
public class SectorJsonSerializer {

    private final ObjectMapper objectMapper;

    /**
     * Map&lt;String, Object&gt;를 JSON 문자열로 직렬화한다.
     *
     * @param data 직렬화할 데이터
     * @return JSON 문자열
     * @throws SectorSerializeException 직렬화 실패 시
     */
    public String serialize(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw new SectorSerializeException(
                    "섹터 데이터 직렬화 실패: " + e.getMessage(), e);
        }
    }
}
