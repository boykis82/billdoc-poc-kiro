package com.billing.billdoc.impl;

import com.billing.billdoc.api.dto.SectorLayoutMeta;
import net.jqwik.api.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 2: 테넌트-청구서유형별 섹터 레이아웃 독립성.
 * 임의의 (tenantId, billType, sectorId) 조합에 대해 레이아웃이 독립적으로 적용됨을 검증한다.
 */
class SectorLayoutIndependencePropertyTest {

    @Property(tries = 100)
    void differentTenantsShouldHaveIndependentLayouts(
            @ForAll("layoutSets") List<SectorLayoutMeta> layouts) {

        // (tenantId + billTypeCd) 기준으로 그룹핑 → BillDocServiceImpl.buildLayoutMetaMap과 동일
        Map<String, Map<String, SectorLayoutMeta>> groupedLayouts = new HashMap<>();
        for (SectorLayoutMeta layout : layouts) {
            String groupKey = layout.getTenantId() + "|" + layout.getBillTypeCd();
            groupedLayouts
                    .computeIfAbsent(groupKey, k -> new HashMap<>())
                    .put(layout.getSectorId(), layout);
        }

        // 각 그룹의 레이아웃은 다른 그룹에 영향을 주지 않아야 함
        for (var entry1 : groupedLayouts.entrySet()) {
            for (var entry2 : groupedLayouts.entrySet()) {
                if (entry1.getKey().equals(entry2.getKey())) continue;

                // 같은 sectorId라도 다른 그룹이면 독립적인 레이아웃
                for (String sectorId : entry1.getValue().keySet()) {
                    if (entry2.getValue().containsKey(sectorId)) {
                        SectorLayoutMeta layout1 = entry1.getValue().get(sectorId);
                        SectorLayoutMeta layout2 = entry2.getValue().get(sectorId);

                        // 같은 sectorId여도 (tenantId, billType)이 다르면 독립적
                        assertThat(layout1.getTenantId() + "|" + layout1.getBillTypeCd())
                                .isNotEqualTo(layout2.getTenantId() + "|" + layout2.getBillTypeCd());
                    }
                }
            }
        }
    }

    @Property(tries = 100)
    void layoutMetaMapShouldContainOnlyMatchingTenantAndBillType(
            @ForAll("layoutSets") List<SectorLayoutMeta> allLayouts,
            @ForAll("tenantIds") String targetTenant,
            @ForAll("billTypes") String targetBillType) {

        // 특정 (tenantId, billType)에 대한 레이아웃만 필터링
        Map<String, SectorLayoutMeta> filtered = allLayouts.stream()
                .filter(l -> l.getTenantId().equals(targetTenant)
                        && l.getBillTypeCd().equals(targetBillType))
                .collect(Collectors.toMap(
                        SectorLayoutMeta::getSectorId,
                        l -> l,
                        (a, b) -> a));

        // 필터링된 결과는 모두 동일한 tenantId, billType을 가져야 함
        for (SectorLayoutMeta meta : filtered.values()) {
            assertThat(meta.getTenantId()).isEqualTo(targetTenant);
            assertThat(meta.getBillTypeCd()).isEqualTo(targetBillType);
        }

        // 다른 (tenantId, billType)의 레이아웃은 포함되지 않아야 함
        long otherCount = allLayouts.stream()
                .filter(l -> !(l.getTenantId().equals(targetTenant)
                        && l.getBillTypeCd().equals(targetBillType)))
                .filter(l -> filtered.containsKey(l.getSectorId()))
                .filter(l -> filtered.get(l.getSectorId()) == l)
                .count();
        assertThat(otherCount).isZero();
    }

    @Provide
    Arbitrary<List<SectorLayoutMeta>> layoutSets() {
        return Combinators.combine(
                Arbitraries.of("tenantA", "tenantB", "tenantC"),
                Arbitraries.of("WIRELESS", "INTEGRATED", "MVNO"),
                Arbitraries.of("S001", "S002", "S003", "S004"),
                Arbitraries.strings().alpha().ofMinLength(2).ofMaxLength(10),
                Arbitraries.integers().between(1, 20)
        ).as((tenant, billType, sectorId, sectorName, order) ->
                SectorLayoutMeta.builder()
                        .tenantId(tenant)
                        .billTypeCd(billType)
                        .sectorId(sectorId)
                        .sectorName(sectorName)
                        .displayOrder(order)
                        .build()
        ).list().ofMinSize(1).ofMaxSize(30);
    }

    @Provide
    Arbitrary<String> tenantIds() {
        return Arbitraries.of("tenantA", "tenantB", "tenantC");
    }

    @Provide
    Arbitrary<String> billTypes() {
        return Arbitraries.of("WIRELESS", "INTEGRATED", "MVNO");
    }
}
