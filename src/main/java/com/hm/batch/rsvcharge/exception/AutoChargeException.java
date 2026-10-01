package com.hm.batch.rsvcharge.exception;

/**
 * 자동/예약충전 처리 중 발생하는 예외. 이력(AP_CUST_PNT_AUTO_CHRG_HIS) 저장 시 ERR_CD 로 그대로 쓸 수 있게
 * 에러코드를 메시지와 함께 들고 다닌다.
 *
 * java-goods-legacy 의 hmmbl.pe.pea.exception.AutoChargeException 을 그대로 가져옴
 * (이름/구조 동일 — 나중에 실제 자동충전 코드에서 가져올 때 헷갈리지 않게 맞춤).
 */
public class AutoChargeException extends RuntimeException {

    private final String errCd;

    public AutoChargeException(String errCd, String message) {
        super(message);
        this.errCd = errCd;
    }

    public AutoChargeException(String errCd, String message, Throwable cause) {
        super(message, cause);
        this.errCd = errCd;
    }

    public String getErrCd() {
        return errCd;
    }
}
