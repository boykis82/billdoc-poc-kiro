package com.billing.billdoc.impl.processor;

import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.SectorData;
import net.jqwik.api.*;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 6: 타입 래퍼 클래스의 정확성.
 * 임의의 Map 데이터에 대해 래퍼 getter 반환값과 Map 직접 조회값이 동일함을 검증한다.
 */
class SummarySectorWrapperPropertyTest {

    @Property(tries = 200)
    void getAccountIdShouldMatchMapValue(
            @ForAll("accountIds") String accountId) {

        Map<String, Object> content = new HashMap<>();
        content.put("accountId", accountId);

        SectorData sectorData = SectorData.builder()
                .sectorId("S001").billType(BillTypeCode.WIRELESS).content(content).build();
        SummarySectorWrapper wrapper = new SummarySectorWrapper(sectorData);

        assertThat(wrapper.getAccountId()).isEqualTo(content.get("accountId"));
    }

    @Property(tries = 200)
    void getContractCountShouldMatchMapValue(
            @ForAll("contractCounts") int contractCount) {

        Map<String, Object> content = new HashMap<>();
        content.put("contractCount", contractCount);

        SectorData sectorData = SectorData.builder()
                .sectorId("S001").billType(BillTypeCode.WIRELESS).content(content).build();
        SummarySectorWrapper wrapper = new SummarySectorWrapper(sectorData);

        assertThat(wrapper.getContractCount())
                .isEqualTo(((Number) content.get("contractCount")).intValue());
    }

    @Property(tries = 200)
    void getBilledAmountShouldMatchMapValue(
            @ForAll("amounts") long billedAmount) {

        Map<String, Object> content = new HashMap<>();
        content.put("billedAmount", billedAmount);

        SectorData sectorData = SectorData.builder()
                .sectorId("S001").billType(BillTypeCode.WIRELESS).content(content).build();
        SummarySectorWrapper wrapper = new SummarySectorWrapper(sectorData);

        assertThat(wrapper.getBilledAmount())
                .isEqualTo(((Number) content.get("billedAmount")).longValue());
    }

    @Property(tries = 200)
    void getUnpaidAmountShouldMatchMapValue(
            @ForAll("amounts") long unpaidAmount) {

        Map<String, Object> content = new HashMap<>();
        content.put("unpaidAmount", unpaidAmount);

        SectorData sectorData = SectorData.builder()
                .sectorId("S001").billType(BillTypeCode.WIRELESS).content(content).build();
        SummarySectorWrapper wrapper = new SummarySectorWrapper(sectorData);

        assertThat(wrapper.getUnpaidAmount())
                .isEqualTo(((Number) content.get("unpaidAmount")).longValue());
    }

    @Property(tries = 50)
    void missingKeysShouldReturnDefaults() {
        Map<String, Object> content = new HashMap<>();
        SectorData sectorData = SectorData.builder()
                .sectorId("S001").billType(BillTypeCode.WIRELESS).content(content).build();
        SummarySectorWrapper wrapper = new SummarySectorWrapper(sectorData);

        assertThat(wrapper.getAccountId()).isNull();
        assertThat(wrapper.getContractCount()).isEqualTo(0);
        assertThat(wrapper.getBilledAmount()).isEqualTo(0L);
        assertThat(wrapper.getUnpaidAmount()).isEqualTo(0L);
    }

    @Provide
    Arbitrary<String> accountIds() {
        return Arbitraries.longs().between(1000000000L, 9999999999L)
                .map(String::valueOf);
    }

    @Provide
    Arbitrary<Integer> contractCounts() {
        return Arbitraries.integers().between(0, 100);
    }

    @Provide
    Arbitrary<Long> amounts() {
        return Arbitraries.longs().between(0L, 10000000L);
    }
}
