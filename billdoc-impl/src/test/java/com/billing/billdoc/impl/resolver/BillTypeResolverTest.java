package com.billing.billdoc.impl.resolver;

import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.Contract;
import com.billing.billdoc.api.dto.ContractType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BillTypeResolverTest {

    private final BillTypeResolver resolver = new BillTypeResolver();

    @Test
    @DisplayName("무선 계약만 존재하면 WIRELESS를 반환한다")
    void wirelessOnly() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.WIRELESS).build(),
                Contract.builder().type(ContractType.WIRELESS).build()
        );
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.WIRELESS);
    }

    @Test
    @DisplayName("MVNO 계약만 존재하면 MVNO를 반환한다")
    void mvnoOnly() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.MVNO).build(),
                Contract.builder().type(ContractType.MVNO).build()
        );
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.MVNO);
    }

    @Test
    @DisplayName("무선 + 유선 혼합이면 INTEGRATED를 반환한다")
    void wirelessAndWired() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.WIRELESS).build(),
                Contract.builder().type(ContractType.WIRED).build()
        );
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.INTEGRATED);
    }

    @Test
    @DisplayName("무선 + 비회선 혼합이면 INTEGRATED를 반환한다")
    void wirelessAndNonLine() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.WIRELESS).build(),
                Contract.builder().type(ContractType.NON_LINE).build()
        );
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.INTEGRATED);
    }

    @Test
    @DisplayName("무선 + 유선 + 비회선 혼합이면 INTEGRATED를 반환한다")
    void wirelessWiredAndNonLine() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.WIRELESS).build(),
                Contract.builder().type(ContractType.WIRED).build(),
                Contract.builder().type(ContractType.NON_LINE).build()
        );
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.INTEGRATED);
    }

    @Test
    @DisplayName("빈 계약 목록이면 IllegalArgumentException을 던진다")
    void emptyList() {
        assertThatThrownBy(() -> resolver.resolve(Collections.emptyList()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("비어있");
    }

    @Test
    @DisplayName("null 계약 목록이면 IllegalArgumentException을 던진다")
    void nullList() {
        assertThatThrownBy(() -> resolver.resolve(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("비어있");
    }

    @Test
    @DisplayName("유선만 존재하면 IllegalStateException을 던진다")
    void wiredOnly() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.WIRED).build()
        );
        assertThatThrownBy(() -> resolver.resolve(contracts))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("결정할 수 없는");
    }

    @Test
    @DisplayName("비회선만 존재하면 IllegalStateException을 던진다")
    void nonLineOnly() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.NON_LINE).build()
        );
        assertThatThrownBy(() -> resolver.resolve(contracts))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("결정할 수 없는");
    }

    @Test
    @DisplayName("유선 + 비회선만 존재하면 IllegalStateException을 던진다")
    void wiredAndNonLineOnly() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.WIRED).build(),
                Contract.builder().type(ContractType.NON_LINE).build()
        );
        assertThatThrownBy(() -> resolver.resolve(contracts))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("결정할 수 없는");
    }

    @Test
    @DisplayName("무선 계약 단건이면 WIRELESS를 반환한다")
    void singleWireless() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.WIRELESS).build()
        );
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.WIRELESS);
    }

    @Test
    @DisplayName("MVNO 계약 단건이면 MVNO를 반환한다")
    void singleMvno() {
        List<Contract> contracts = List.of(
                Contract.builder().type(ContractType.MVNO).build()
        );
        assertThat(resolver.resolve(contracts)).isEqualTo(BillTypeCode.MVNO);
    }
}
