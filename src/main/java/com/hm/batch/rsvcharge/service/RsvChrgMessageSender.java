package com.hm.batch.rsvcharge.service;

import com.hm.batch.rsvcharge.dto.RsvChargeTargetDto;
import com.hm.batch.rsvcharge.dto.RsvChrgResultDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 예약충전 결과 고객 안내 메시지(앱푸시/문자) 발송 (2026-10-30 추가, 껍데기).
 * TODO 실제 발송 모듈(회사 앱푸시/알림톡 연동) 미확인 - 지금은 로그만 남긴다.
 *
 * 발송 실패가 배치를 멈추거나 다음 고객 처리에 영향을 주면 안 되므로, 여기서 나는 예외는 전부 삼키고 로그만 남긴다.
 * (결제/이력은 이미 끝난 뒤라 메시지 실패로 되돌릴 것도 없음)
 *
 * 정책서 문구 (결제 시 자동충전 및 최대 사용 가능 금액 노출 기준 3번):
 *   - 보유 한도 초과(LMT_EXCD)          → "보유 한도 초과로 예약충전 실패" 앱푸시
 *   - 빌링키 유효성 상실(카드 재발급 등) → "결제 수단 정보 유효하지 않음으로 충전 실패" 앱푸시
 */
@Component
public class RsvChrgMessageSender {

    private static final Logger log = LoggerFactory.getLogger(RsvChrgMessageSender.class);

    /** 결과에 따라 성공/실패 메시지를 발송한다. */
    public void sendResult(String batchName, RsvChargeTargetDto t, RsvChrgResultDto result) {
        try {
            if (result.isSuccess()) {
                sendChargeSuccess(batchName, t, result.getChargeAmt());
            } else {
                sendChargeFail(batchName, t, result.getErrCd(), result.getErrMsg());
            }
        } catch (Exception e) {
            log.error("  - [{} 메시지 발송 실패] mcustNo={}, reqSeq={}", batchName, t.getMcustNo(), t.getReqSeq(), e);
        }
    }

    private void sendChargeSuccess(String batchName, RsvChargeTargetDto t, int chargeAmt) {
        // TODO 실제 발송 (예: "예약충전 {chargeAmt}원이 충전되었습니다.")
        log.info("  - [{} 메시지(성공)] mcustNo={}, reqSeq={}, 충전금액={}", batchName, t.getMcustNo(), t.getReqSeq(), chargeAmt);
    }

    private void sendChargeFail(String batchName, RsvChargeTargetDto t, String errCd, String errMsg) {
        // TODO 실제 발송 - errCd 별 고객 안내 문구 매핑 (위 정책서 문구 참고)
        log.info("  - [{} 메시지(실패)] mcustNo={}, reqSeq={}, errCd={}, 사유={}", batchName, t.getMcustNo(), t.getReqSeq(), errCd, errMsg);
    }
}
