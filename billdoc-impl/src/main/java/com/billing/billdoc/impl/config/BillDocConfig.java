package com.billing.billdoc.impl.config;

import com.billing.billdoc.api.spi.SectorProcessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 청구서 발행 시스템 Spring 설정 클래스.
 * <p>
 * ObjectMapper 빈과 SectorProcessor processorMap 빈을 구성한다.
 * processorMap은 모든 SectorProcessor 빈을 수집하여 getSectorId()를 키로 매핑한다.
 */
@Configuration
public class BillDocConfig {

    /**
     * JSON 처리용 ObjectMapper 빈.
     * 알 수 없는 프로퍼티 무시 설정으로 JSON 스키마 변경에 유연하게 대응한다.
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
    }

    /**
     * SectorProcessor processorMap 빈.
     * Spring 컨텍스트에 등록된 모든 SectorProcessor 빈을 수집하여
     * getSectorId()를 키로 하는 Map으로 구성한다.
     * BillDocAssembler에 주입되어 섹터별 프로세서 라우팅에 사용된다.
     *
     * @param processors Spring 컨텍스트에 등록된 모든 SectorProcessor 빈 목록
     * @return sectorId → SectorProcessor 매핑
     */
    @Bean
    public Map<String, SectorProcessor> processorMap(List<SectorProcessor> processors) {
        return processors.stream()
                .collect(Collectors.toMap(
                        SectorProcessor::getSectorId,
                        Function.identity(),
                        (existing, replacement) -> {
                            // 동일 sectorId에 대해 order가 낮은(우선순위 높은) 프로세서 선택
                            return existing.getOrder() <= replacement.getOrder()
                                    ? existing : replacement;
                        }));
    }
}
