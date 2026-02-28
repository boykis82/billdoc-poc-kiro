package com.billing.billdoc.api.dto;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SectorDataTest {

    @Test
    @DisplayName("get() - content에서 올바른 타입의 값을 반환한다")
    void getReturnsValueWithCorrectType() {
        SectorData sectorData = SectorData.builder()
                .sectorId("S001")
                .tenantId("tenantA")
                .billType(BillTypeCode.WIRELESS)
                .content(Map.of(
                        "accountId", "1000000001",
                        "contractCount", 3,
                        "billedAmount", 55000L
                ))
                .build();

        assertThat(sectorData.get("accountId", String.class)).isEqualTo("1000000001");
        assertThat(sectorData.get("contractCount", Integer.class)).isEqualTo(3);
        assertThat(sectorData.get("billedAmount", Long.class)).isEqualTo(55000L);
    }

    @Test
    @DisplayName("get() - 존재하지 않는 키에 대해 null을 반환한다")
    void getReturnsNullForMissingKey() {
        SectorData sectorData = SectorData.builder()
                .sectorId("S001")
                .content(Map.of("accountId", "1000000001"))
                .build();

        assertThat(sectorData.get("nonExistentKey", String.class)).isNull();
    }

    @Test
    @DisplayName("get() - null 값에 대해 null을 반환한다")
    void getReturnsNullForNullValue() {
        Map<String, Object> content = new HashMap<>();
        content.put("nullField", null);

        SectorData sectorData = SectorData.builder()
                .sectorId("S001")
                .content(content)
                .build();

        assertThat(sectorData.get("nullField", String.class)).isNull();
    }

    @Test
    @DisplayName("get() - 타입 불일치 시 sectorId, key, 기대/실제 타입을 포함한 ClassCastException을 던진다")
    void getThrowsClassCastExceptionWithDescriptiveMessage() {
        SectorData sectorData = SectorData.builder()
                .sectorId("S001")
                .content(Map.of("contractCount", 3))
                .build();

        assertThatThrownBy(() -> sectorData.get("contractCount", String.class))
                .isInstanceOf(ClassCastException.class)
                .hasMessageContaining("S001")
                .hasMessageContaining("contractCount")
                .hasMessageContaining("String")
                .hasMessageContaining("Integer");
    }

    @Test
    @DisplayName("Builder 패턴으로 SectorData를 생성할 수 있다")
    void builderCreatesInstance() {
        SectorData sectorData = SectorData.builder()
                .sectorId("S002")
                .tenantId("tenantB")
                .billType(BillTypeCode.INTEGRATED)
                .content(Map.of("key", "value"))
                .build();

        assertThat(sectorData.getSectorId()).isEqualTo("S002");
        assertThat(sectorData.getTenantId()).isEqualTo("tenantB");
        assertThat(sectorData.getBillType()).isEqualTo(BillTypeCode.INTEGRATED);
        assertThat(sectorData.getContent()).containsEntry("key", "value");
    }
}
