package com.hm.batch.rsvcharge.service;

import com.hm.batch.rsvcharge.dto.CustInfoDto;
import com.hm.batch.rsvcharge.dto.RsvChargeTargetDto;
import com.hm.batch.rsvcharge.dto.RsvChrgHisInsertDto;
import com.hm.batch.rsvcharge.dto.RsvChrgResultDto;
import com.hm.batch.rsvcharge.exception.AutoChargeException;
import com.hm.batch.rsvcharge.mapper.RsvChargeBatchMapper;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 금액부족(RSV_CHRG_MTHD_GBCD='01') 예약충전 배치의 비즈니스 로직. RsvChrgSchdService 와 짝 -
 * 결제 호출부는 그쪽과 완전히 동일한 구조 (java-goods-legacy PEAAutoChargeServiceImpl 이름 맞춤).
 * 2026-10-01: 토스 결제/NICE 충전 호출부(postJson 등)는 RsvChrgSchdService 와 완전히 동일해서
 * TossPaymentClient 로 분리함 (rsvcharge 는 캡처 영역이 아니라 직접 설계한 배치라 중복 제거 가능).
 *
 * 근거: docs/예약충전-배치-실행가이드.md
 */
@Service
public class RsvChrgBalService {

    private static final Logger log = LoggerFactory.getLogger(RsvChrgBalService.class);

    private static final String RSV_CHRG_MTHD_BAL = "01"; // 예약충전방법구분코드: 금액부족
    private static final String TRAN_TYPE_CHRG     = "10"; // 거래유형구분코드: 적립(충전)
    private static final String PROC_RST_SUCCESS   = "01";
    private static final String PROC_RST_FAIL      = "02";

    @Autowired
    private RsvChargeBatchMapper rsvChargeBatchMapper;

    @Autowired
    private TossPaymentClient tossPaymentClient;

    @Autowired
    private RsvChrgMessageSender rsvChrgMessageSender;

    public void processRsvChrgBalBatch() {
        processRsvChrgBalBatch(LocalDate.now());
    }

    public void processRsvChrgBalBatch(LocalDate baseDt) {
        Map<String, Object> params = new HashMap<>();
        params.put("baseDt", baseDt);

        List<RsvChargeTargetDto> targets = rsvChargeBatchMapper.selectRsvChrgTargetByBalance(params);
        log.info(">>> [금액부족 예약충전] baseDt={}, 대상 {}건", baseDt, targets.size());

        // 건별로 결과 메시지 발송 (2026-10-30). chargeOne 이 결과를 돌려주고, 예상 못 한 예외(DB 오류 등)는
        // 여기서 잡아 실패로 처리 - 한 건 오류로 나머지 고객 처리가 멈추지 않게.
        int successCnt = 0;
        int failCnt = 0;
        for (RsvChargeTargetDto t : targets) {
            RsvChrgResultDto result;
            try {
                result = chargeOne(t);
            } catch (Exception e) {
                log.error("  - [금액부족 충전 오류] 예상치 못한 예외 - mcustNo={}, reqSeq={}", t.getMcustNo(), t.getReqSeq(), e);
                result = RsvChrgResultDto.fail("SYS_ERR", e.getMessage());
            }

            if (result.isSuccess()) {
                successCnt++;
            } else {
                failCnt++;
            }
            rsvChrgMessageSender.sendResult("금액부족", t, result);
        }
        log.info(">>> [금액부족 예약충전 완료] baseDt={}, 대상 {}건, 성공 {}건, 실패 {}건", baseDt, targets.size(), successCnt, failCnt);
    }

    /**
     * 대상 1건 결제. RsvChrgSchdService.chargeOne() 과 동일 순서(빌링키 확인 → 토스 결제 →
     * NICE 포인트 충전 → 실패 시 취소 → 이력 등록). rsvChrgPrdGbcd/rsvChrgDluGbcd 는 지정일 전용
     * 필드라 이 배치에선 null 로 남긴다.
     */
    private RsvChrgResultDto chargeOne(RsvChargeTargetDto t) {
        // 보유한도 체크 (2026-10-12). 정책: 배치 시점에 "잔액 + 충전금액 > 보유한도" 가 예상되면 결제하지 않고 스킵.
        // 한도까지만 잘라서 충전하지 않는다(자동충전과 다름) - 이번 회차는 통째로 건너뜀.
        // 보유한도는 쿼리에서 설정이 없으면 기본 50만으로 채워서 내려오므로 null 아님.
        if (t.getPeAvalPnt() + t.getRsvChrgAmt() > t.getHoldLmtPnt()) {
            log.warn("  - [금액부족 충전 스킵] 보유한도 초과 예상 - mcustNo={}, reqSeq={}, 잔액={}, 충전금액={}, 보유한도={}",
                    t.getMcustNo(), t.getReqSeq(), t.getPeAvalPnt(), t.getRsvChrgAmt(), t.getHoldLmtPnt());
            insertAutoChrgHis(t, null, 0, PROC_RST_FAIL, "LMT_EXCD", "보유 한도 초과로 예약충전 실패");
            return RsvChrgResultDto.fail("LMT_EXCD", "보유 한도 초과로 예약충전 실패");
        }

        if (t.getPty1BillKey() == null || t.getPty1BillKey().isEmpty()) {
            log.warn("  - [금액부족 충전 스킵] 1순위 계좌 빌링키 없음 - mcustNo={}, reqSeq={}", t.getMcustNo(), t.getReqSeq());
            insertAutoChrgHis(t, null, 0, PROC_RST_FAIL, "NO_BILLKEY", "1순위 계좌 빌링키가 없습니다.");
            return RsvChrgResultDto.fail("NO_BILLKEY", "1순위 계좌 빌링키가 없습니다.");
        }

        int chargeAmt = t.getRsvChrgAmt();

        CustInfoDto custInfo = rsvChargeBatchMapper.selectCustInfo(t.getMcustNo());
        String customerEmail = custInfo == null ? null : custInfo.getEmailAddr();
        String customerName = custInfo == null ? null : custInfo.getCustNm();

        JSONObject tossPayment;
        try {
            tossPayment = tossPaymentClient.requestTossBillingPayment(t.getPty1BillKey(), t.getPty1CustKey(), chargeAmt,
                    tossPaymentClient.makeOrderId(t), "예약충전(금액부족)", customerEmail, customerName);
        } catch (Exception e) {
            String errCd = e instanceof AutoChargeException ? ((AutoChargeException) e).getErrCd() : "BILLING_FAILED";
            log.warn("  - [금액부족 충전 실패] mcustNo={}, reqSeq={}, pty1AcntSeq={}, amount={}, 사유={}",
                    t.getMcustNo(), t.getReqSeq(), t.getPty1AcntSeq(), chargeAmt, e.getMessage());
            insertAutoChrgHis(t, null, chargeAmt, PROC_RST_FAIL, errCd, e.getMessage());
            return RsvChrgResultDto.fail(errCd, e.getMessage());
        }

        String paymentKey = (String) tossPayment.get("paymentKey");
        Object totalAmountObj = tossPayment.get("totalAmount");
        int realChrgAmt = totalAmountObj == null ? chargeAmt : ((Number) totalAmountObj).intValue();

        boolean niceSuccess = tossPaymentClient.requestNiceCharge(t.getMcustNo(), realChrgAmt);
        if (!niceSuccess) {
            String errMsg = "NICE 포인트 충전 실패";
            try {
                tossPaymentClient.requestTossPaymentCancel(paymentKey, "NICE 포인트 충전 실패로 인한 자동 취소");
            } catch (Exception cancelEx) {
                log.error("NICE 충전 실패 후 토스 결제 취소도 실패 - paymentKey: {}", paymentKey, cancelEx);
                errMsg = "NICE 포인트 충전 실패, 토스 결제 취소도 실패: " + cancelEx.getMessage();
            }
            insertAutoChrgHis(t, paymentKey, realChrgAmt, PROC_RST_FAIL, "NICE_FAIL", errMsg);
            return RsvChrgResultDto.fail("NICE_FAIL", errMsg);
        }

        log.info("  - [금액부족 충전 성공] mcustNo={}, reqSeq={}, pty1AcntSeq={}, amount={}, paymentKey={}",
                t.getMcustNo(), t.getReqSeq(), t.getPty1AcntSeq(), realChrgAmt, paymentKey);
        // 여기까지 오면 돈은 이미 결제/충전됨 - 이력 저장이 실패해도 고객에겐 "성공"이 맞다.
        // 예외를 그대로 던지면 루프에서 실패 메시지가 나가버리므로 여기서 잡고 성공으로 돌려준다.
        // (단 성공 이력이 없으면 중복방지에 안 걸려 재실행 시 다시 결제될 수 있음 - 반드시 확인해야 하는 상황이라 ERROR 로그)
        try {
            insertAutoChrgHis(t, paymentKey, realChrgAmt, PROC_RST_SUCCESS, null, null);
        } catch (Exception e) {
            log.error("  - [금액부족 충전 성공했으나 이력 저장 실패] 재실행 시 중복 결제 주의 - mcustNo={}, reqSeq={}, amount={}, paymentKey={}",
                    t.getMcustNo(), t.getReqSeq(), realChrgAmt, paymentKey, e);
        }
        return RsvChrgResultDto.success(realChrgAmt);
    }

    private void insertAutoChrgHis(RsvChargeTargetDto t, String paymentKey, int realChrgAmt,
                                   String procRstGbcd, String errCd, String errMsgCntn) {
        RsvChrgHisInsertDto his = new RsvChrgHisInsertDto();
        his.setMcustNo(t.getMcustNo());
        his.setTranTypeGbcd(TRAN_TYPE_CHRG);
        his.setReqSeq(t.getReqSeq());
        his.setPaymentKey(paymentKey);
        his.setRsvChrgMthdGbcd(RSV_CHRG_MTHD_BAL);
        his.setRsvBsicAmtGbcd(t.getRsvBsicAmtGbcd());
        his.setRealChrgAmt(PROC_RST_SUCCESS.equals(procRstGbcd) ? realChrgAmt : 0);
        his.setAcntSeq(t.getPty1AcntSeq());
        his.setBankGbcd(t.getPty1BankGbcd());
        his.setAcntNo(t.getPty1AcntNo());
        his.setProcRstGbcd(procRstGbcd);
        // RsvChrgSchdService 와 동일 - ERR_CD VARCHAR2(10) 초과 방어 (ORA-12899 실제 확인됨)
        his.setErrCd(tossPaymentClient.truncate(errCd, 10));
        his.setErrMsgCntn(tossPaymentClient.truncate(errMsgCntn, 300));
        rsvChargeBatchMapper.insertRsvChrgHis(his);
    }
}
