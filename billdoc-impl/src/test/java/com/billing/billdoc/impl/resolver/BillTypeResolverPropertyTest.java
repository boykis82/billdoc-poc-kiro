package com.billing.billdoc.impl.resolver;

import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.Contract;
import com.billing.billdoc.api.dto.ContractType;
import net.jqwik.api.*;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 1: 청구서 유형 결정의 완전성.
 * 임의의 비어있지 않은 계약 목록에 대해 유형 결정 규칙을 검증한다.
 */
class BillTypeResolverPropertyTest {

    private final BillTypeResolver resolver = new BillTypeResolver();

    @Property(tries = 200)
    void wirelessOnlyContractsShouldResolveToWireless(
            @ForAll("wirelessOnlyContracts") List<Contract> contracts) {
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.WIRELESS);
    }

    @Property(tries = 200)
    void mvnoOnlyContractsShouldResolveToMvno(
            @ForAll("mvnoOnlyContracts") List<Contract> contracts) {
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.MVNO);
    }

    @Property(tries = 200)
    void mixedContractsShouldResolveToIntegrated(
            @ForAll("mixedContracts") List<Contract> contracts) {
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.INTEGRATED);
    }

    @Provide
    Arbitrary<List<Contract>> wirelessOnlyContracts() {
        return Arbitraries.of(ContractType.WIRELESS)
                .map(t -> Contract.builder().type(t).build())
                .list().ofMinSize(1).ofMaxSize(10);
    }

    @Provide
    Arbitrary<List<Contract>> mvnoOnlyContracts() {
        return Arbitraries.of(ContractType.MVNO)
                .map(t -> Contract.builder().type(t).build())
                .list().ofMinSize(1).ofMaxSize(10);
    }

    @Provide
    Arbitrary<List<Contract>> mixedContracts() {
        // 무선 + 비무선(유선 or 비회선) 혼합 보장
        Arbitrary<Contract> wireless = Arbitraries.of(ContractType.WIRELESS)
                .map(t -> Contract.builder().type(t).build());
        Arbitrary<Contract> nonWireless = Arbitraries.of(ContractType.WIRED, ContractType.NON_LINE)
                .map(t -> Contract.builder().type(t).build());

        return Combinators.combine(
                wireless.list().ofMinSize(1).ofMaxSize(5),
                nonWireless.list().ofMinSize(1).ofMaxSize(5)
        ).as((w, nw) -> {
            List<Contract> all = new java.util.ArrayList<>(w);
            all.addAll(nw);
            java.util.Collections.shuffle(all);
            return all;
        });
    }
}
