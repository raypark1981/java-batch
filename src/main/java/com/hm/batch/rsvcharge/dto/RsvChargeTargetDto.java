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

    private Integer pty2AcntSeq;         // 2순위 계좌 (참고용 - 이번 배치는 1순위만 사용)
    private String pty2BillKey;
    private String pty2BankGbcd;
    private String pty2AcntNo;
}
