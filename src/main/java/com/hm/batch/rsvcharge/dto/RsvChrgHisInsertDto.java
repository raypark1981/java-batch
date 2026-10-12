package com.hm.batch.rsvcharge.dto;

import lombok.Data;

/**
 * MMALL.AP_CUST_PNT_AUTO_CHRG_HIS 배치 결제 이력 INSERT 파라미터.
 * java-goods-legacy PEAPntAutoChrgHisVO 와 같은 테이블을 쓰지만, 배치는 예약충전(CHRG_TYPE_GBCD='02')
 * 전용이라 예약 관련 필드(rsvChrgMthdGbcd/rsvChrgPrdGbcd/rsvChrgDluGbcd/reqSeq)를 항상 채운다.
 */
@Data
public class RsvChrgHisInsertDto {

    private String mcustNo;
    private String tranTypeGbcd;      // 거래유형구분코드 (10=적립, 20=적립취소)
    private Integer reqSeq;           // 예약충전신청SEQ (중복 실행 방지용)
    private String orderId;
    private String paymentKey;
    private String rsvChrgMthdGbcd;   // 예약충전방법구분코드 (01=금액부족, 02=지정일)
    private String rsvChrgPrdGbcd;    // 예약충전주기구분코드 (지정일 배치만, 금액부족은 null)
    private String rsvChrgDluGbcd;    // 예약충전일구분코드 (지정일 배치만, 금액부족은 null)
    private String rsvBsicAmtGbcd;
    private Integer realChrgAmt;         // 실충전금액 (성공 시 결제 금액, 실패는 0). ACNT_CHRG_AMT 컬럼은 삭제됨
    private Integer acntSeq;
    private String bankGbcd;
    private String acntNo;
    private String bankAcntNm;
    private String procRstGbcd;       // 처리결과구분코드 (01=성공, 02=실패)
    private String errCd;
    private String errMsgCntn;
}
