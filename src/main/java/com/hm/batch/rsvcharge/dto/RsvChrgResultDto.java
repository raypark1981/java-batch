package com.hm.batch.rsvcharge.dto;

import lombok.Getter;

/**
 * 예약충전 1건 처리 결과 (chargeOne 반환값, 2026-10-30 추가).
 * chargeOne 은 실패해도 예외를 던지지 않고 이력만 남기고 끝나는 경로가 많아서(한도초과/빌링키없음/토스실패/NICE실패),
 * "예외 없이 끝남 = 성공" 으로 판단할 수 없다. 그래서 결과를 명시적으로 돌려주고, 호출부(배치 루프)가
 * 이 값으로 성공/실패 메시지를 발송한다.
 */
@Getter
public class RsvChrgResultDto {

    private final boolean success;
    private final int chargeAmt;     // 성공 시 실충전금액, 실패 시 0
    private final String errCd;      // 실패 시 이력 ERR_CD 와 같은 코드 (LMT_EXCD, NO_BILLKEY, NICE_FAIL 등)
    private final String errMsg;     // 실패 사유

    private RsvChrgResultDto(boolean success, int chargeAmt, String errCd, String errMsg) {
        this.success = success;
        this.chargeAmt = chargeAmt;
        this.errCd = errCd;
        this.errMsg = errMsg;
    }

    public static RsvChrgResultDto success(int chargeAmt) {
        return new RsvChrgResultDto(true, chargeAmt, null, null);
    }

    public static RsvChrgResultDto fail(String errCd, String errMsg) {
        return new RsvChrgResultDto(false, 0, errCd, errMsg);
    }
}
