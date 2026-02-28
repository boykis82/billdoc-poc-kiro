package com.billing.billdoc.impl.processor.reissue;

/**
 * 미납 정보 조회 서비스 인터페이스.
 * <p>
 * 재발행 시 실시간 미납 정보를 조회하기 위한 서비스이다.
 */
public interface UnpaidInfoService {

    /**
     * 청구계정의 현재 미납 정보를 실시간으로 조회한다.
     *
     * @param accountId 청구계정 ID
     * @return 미납 정보
     */
    UnpaidInfo getCurrentUnpaidInfo(String accountId);
}
