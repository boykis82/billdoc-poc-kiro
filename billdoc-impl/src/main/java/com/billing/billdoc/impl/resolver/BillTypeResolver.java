package com.billing.billdoc.impl.resolver;

import com.billing.billdoc.api.dto.BillTypeCode;
import com.billing.billdoc.api.dto.Contract;
import com.billing.billdoc.api.dto.ContractType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 청구서 유형 결정기.
 * 청구계정에 묶인 계약 구성을 분석하여 청구서 유형을 결정한다.
 */
@Component
public class BillTypeResolver {

    /**
     * 계약 목록을 분석하여 청구서 유형을 결정한다.
     *
     * @param contracts 청구계정에 묶인 계약 목록
     * @return 결정된 청구서 유형 코드
     * @throws IllegalArgumentException 계약 목록이 비어있는 경우
     * @throws IllegalStateException    청구서 유형을 결정할 수 없는 계약 구성인 경우
     */
    public BillTypeCode resolve(List<Contract> contracts) {
        if (contracts == null || contracts.isEmpty()) {
            throw new IllegalArgumentException("계약 목록이 비어있어 청구서 유형을 결정할 수 없습니다.");
        }

        boolean hasWireless = contracts.stream()
                .anyMatch(c -> c.getType() == ContractType.WIRELESS);
        boolean hasNonWireless = contracts.stream()
                .anyMatch(c -> c.getType() == ContractType.WIRED
                        || c.getType() == ContractType.NON_LINE);
        boolean allMvno = contracts.stream()
                .allMatch(c -> c.getType() == ContractType.MVNO);

        if (allMvno) {
            return BillTypeCode.MVNO;
        }
        if (hasWireless && hasNonWireless) {
            return BillTypeCode.INTEGRATED;
        }
        if (hasWireless && !hasNonWireless) {
            return BillTypeCode.WIRELESS;
        }
        throw new IllegalStateException(
                "청구서 유형을 결정할 수 없는 계약 구성입니다: " + contracts);
    }
}
