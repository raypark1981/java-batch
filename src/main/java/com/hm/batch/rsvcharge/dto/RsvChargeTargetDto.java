package com.hm.batch.rsvcharge.dto;

import lombok.Data;

/**
 * 예약충전 배치 - "오늘 실행 대상" 수집 결과 1건. (RsvChargeBatchMapper 의 두 쿼리 공용 결과)
 *
 * 근거: docs/예약충전-배치-수집쿼리.md, mapper/rsvcharge/RsvChargeBatchMapper.xml
 * 원본 테이블: java-goods-legacy(MMALL 스키마) 의 AP_CUST_RSV_CHRG_REQ_DTL 등.
 */
@Data
public class RsvChargeTargetDto {

    private String mcustNo;              // 통합고객번호
    private Integer reqSeq;              // 신청순번

    // 지정일 배치(selectRsvChrgTargetBySchedule) 에서만 채워짐
    private String rsvChrgPridGbcd;      // 01=매주 / 02=매월
    private String rsvChrgDluGbcd;       // 01~07 요일 (매주 전용. 2026-10-07 08 말일 폐지)
    private String rsvChrgDlu;           // 매월 충전일 '1'~'31' (그 달에 없는 날이면 말일에 실행)

    // 금액부족 배치(selectRsvChrgTargetByBalance) 에서만 채워짐
    private Integer avlbPnt;             // 현재 가용포인트 (없으면 0)

    private String rsvBsicAmtGbcd;       // 예약기준금액구분코드
    private Integer rsvBsicAmt;          // 예약기준금액 (금액부족 배치의 판단 기준값)
    private Integer rsvChrgAmt;          // 예약충전금액 (실제 이번에 충전할 금액). 컬럼명 AP_CUST_RSV_CHRG_REQ_DTL.RSV_CHRG_AMT (2026-10-02 정정: ACNT_CHRG_AMT 아님)

    // 보유한도 체크용 (두 배치 공통, 2026-10-12 추가)
    private Integer peAvalPnt;           // 선불 보유 잔액 (PE_CUST_PNT_INF.AVAL_PNT, 없으면 0)
    private Integer holdLmtPnt;          // 보유한도 (CERT_YN='Y' → 200만 / 아니면 50만). 설정 없으면 기본 50만

    private Integer pty1AcntSeq;         // 1순위 계좌
    private String pty1BillKey;          // 1순위 계좌 토스 빌링키 (실제 결제 호출에 필요)
    private String pty1CustKey;          // 1순위 계좌 토스 customerKey (빌링 결제 요청 필수값)
    private String pty1BankGbcd;
    private String pty1AcntNo;

    private Integer pty2AcntSeq;         // 2순위 계좌 (1순위 토스 결제가 실패하면 이 계좌로 한 번 더 시도)
    private String pty2BillKey;
    private String pty2CustKey;          // 2순위 계좌 토스 customerKey
    private String pty2BankGbcd;
    private String pty2AcntNo;

    /** 결제를 시도할 계좌 1건 (빌링키 결제에 필요한 값 + 이력에 남길 계좌 정보). */
    @Data
    public static class ChargeAcnt {
        private Integer acntSeq;
        private String billKey;
        private String custKey;
        private String bankGbcd;
        private String acntNo;
    }

    /**
     * 결제를 시도할 계좌를 시도 순서대로 돌려준다: 1순위 → 2순위. 최대 2건.
     * 빌링키가 없는 계좌(삭제된 계좌는 조인이 안 돼 빌링키가 NULL)와, 1순위와 같은 계좌를 가리키는 2순위는 뺀다.
     * MyBatis 가 값으로 채우지 않도록 get 접두어를 쓰지 않는다.
     */
    public java.util.List<ChargeAcnt> chargeAcnts() {
        java.util.List<ChargeAcnt> list = new java.util.ArrayList<>();
        addIfUsable(list, pty1AcntSeq, pty1BillKey, pty1CustKey, pty1BankGbcd, pty1AcntNo);
        // 2순위 계좌가 있고(null 아님), 1순위와 다른 계좌일 때만 후보에 넣는다
        if (pty2AcntSeq != null && !pty2AcntSeq.equals(pty1AcntSeq)) {
            addIfUsable(list, pty2AcntSeq, pty2BillKey, pty2CustKey, pty2BankGbcd, pty2AcntNo);
        }
        return list;
    }

    private void addIfUsable(java.util.List<ChargeAcnt> list, Integer acntSeq, String billKey, String custKey,
                             String bankGbcd, String acntNo) {
        if (billKey == null || billKey.isEmpty()) {
            return;
        }
        ChargeAcnt acnt = new ChargeAcnt();
        acnt.setAcntSeq(acntSeq);
        acnt.setBillKey(billKey);
        acnt.setCustKey(custKey);
        acnt.setBankGbcd(bankGbcd);
        acnt.setAcntNo(acntNo);
        list.add(acnt);
    }
}
