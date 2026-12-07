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
 * 지정일(RSV_CHRG_MTHD_GBCD='02') 예약충전 배치의 비즈니스 로직.
 * 캡처된 실제 구조(BatADBDelExpyVdoService 참고)를 따라 Tasklet 에서 로직을 분리한 것 -
 * Tasklet은 이 서비스 메서드 하나만 호출한다.
 *
 * 2026-09-30 재정렬: 결제 호출부를 java-goods-legacy 의
 * PEAAutoChargeServiceImpl.requestAutoCharge() 와 **이름/구조를 최대한 똑같이** 맞춤.
 * 2026-10-01: 토스 결제/NICE 충전 호출부(postJson 등)는 RsvChrgBalService 와 완전히 동일해서
 * TossPaymentClient 로 분리함 (rsvcharge 는 캡처 영역이 아니라 직접 설계한 배치라 중복 제거 가능).
 *
 * 근거: docs/예약충전-배치-실행가이드.md
 */
@Service
public class RsvChrgSchdService {

    private static final Logger log = LoggerFactory.getLogger(RsvChrgSchdService.class);

    // 문서(공통코드.md) 근거
    private static final String RSV_CHRG_MTHD_SCHD = "02"; // 예약충전방법구분코드: 지정일
    private static final String TRAN_TYPE_CHRG     = "10"; // 거래유형구분코드: 적립(충전)
    private static final String PROC_RST_SUCCESS   = "01"; // 처리결과구분코드: 성공
    private static final String PROC_RST_FAIL      = "02"; // 처리결과구분코드: 실패

    @Autowired
    private RsvChargeBatchMapper rsvChargeBatchMapper;

    @Autowired
    private TossPaymentClient tossPaymentClient;

    @Autowired
    private RsvChrgMessageSender rsvChrgMessageSender;

    public void processRsvChrgSchdBatch() {
        processRsvChrgSchdBatch(LocalDate.now());
    }

    /** baseDt 를 명시적으로 넘기고 싶을 때 (테스트/재실행용) */
    public void processRsvChrgSchdBatch(LocalDate baseDt) {
        Map<String, Object> params = new HashMap<>();
        params.put("baseDt", baseDt);

        // 무효 조합(지정일인데 유효 주기/일 조합이 아닌 것) 모니터링 - 로그만 남기고 스킵
        List<Map<String, Object>> invalid = rsvChargeBatchMapper.selectInvalidScheduleCombos(params);
        for (Map<String, Object> row : invalid) {
            log.warn(">>> [예약충전-무효조합] 실행 대상에서 제외됨: {}", row);
        }

        List<RsvChargeTargetDto> targets = rsvChargeBatchMapper.selectRsvChrgTargetBySchedule(params);
        log.info(">>> [지정일 예약충전] baseDt={}, 대상 {}건", baseDt, targets.size());

        // 건별로 결과 메시지 발송 (2026-10-30). chargeOne 이 결과를 돌려주고, 예상 못 한 예외(DB 오류 등)는
        // 여기서 잡아 실패로 처리 - 한 건 오류로 나머지 고객 처리가 멈추지 않게.
        int successCnt = 0;
        int failCnt = 0;
        for (RsvChargeTargetDto t : targets) {
            RsvChrgResultDto result;
            try {
                result = chargeOne(t);
            } catch (Exception e) {
                log.error("  - [지정일 충전 오류] 예상치 못한 예외 - mcustNo={}, reqSeq={}", t.getMcustNo(), t.getReqSeq(), e);
                result = RsvChrgResultDto.fail("SYS_ERR", e.getMessage());
            }

            if (result.isSuccess()) {
                successCnt++;
            } else {
                failCnt++;
            }
            rsvChrgMessageSender.sendResult("지정일", t, result);
        }
        log.info(">>> [지정일 예약충전 완료] baseDt={}, 대상 {}건, 성공 {}건, 실패 {}건", baseDt, targets.size(), successCnt, failCnt);
    }

    /**
     * 대상 1건 결제. PEAAutoChargeServiceImpl.requestAutoCharge() 와 동일 순서:
     * 빌링키 확인 → 토스 결제 → NICE 포인트 충전 → (NICE 실패 시 토스 결제 취소) → 이력 등록.
     * 자동충전과 다른 점: 충전금액을 산정(PEAAutoChargeUtil.calculateChargeAmount)하지 않고
     * 등록 시점에 고정된 RSV_CHRG_AMT 를 그대로 쓴다.
     * 계좌는 1순위 → 2순위 순으로 시도한다(2026-12-02): 1순위 토스 결제가 실패하면 2순위로 한 번 더. 결제는 최대 2번.
     * 단 결제 승인 타임아웃(CONN_ERROR)은 이중 결제를 막으려고 2순위로 넘어가지 않고, NICE 충전 실패는 계좌 문제가 아니라 재시도하지 않는다.
     */
    private RsvChrgResultDto chargeOne(RsvChargeTargetDto t) {
        // 보유한도 체크 (2026-10-12). 정책: 배치 시점에 "잔액 + 충전금액 > 보유한도" 가 예상되면 결제하지 않고 스킵.
        // 한도까지만 잘라서 충전하지 않는다(자동충전과 다름) - 이번 회차는 통째로 건너뜀.
        // 보유한도는 쿼리에서 설정이 없으면 기본 50만으로 채워서 내려오므로 null 아님.
        if (t.getPeAvalPnt() + t.getRsvChrgAmt() > t.getHoldLmtPnt()) {
            log.warn("  - [지정일 충전 스킵] 보유한도 초과 예상 - mcustNo={}, reqSeq={}, 잔액={}, 충전금액={}, 보유한도={}",
                    t.getMcustNo(), t.getReqSeq(), t.getPeAvalPnt(), t.getRsvChrgAmt(), t.getHoldLmtPnt());
            insertAutoChrgHis(t, null, null, 0, PROC_RST_FAIL, "LMT_EXCD", "보유 한도 초과로 예약충전 실패");
            return RsvChrgResultDto.fail("LMT_EXCD", "보유 한도 초과로 예약충전 실패");
        }

        // 결제를 시도할 계좌: 1순위 → 2순위 (빌링키 없는 계좌는 제외). 하나도 없으면 결제할 수 없다.
        List<RsvChargeTargetDto.ChargeAcnt> acnts = t.chargeAcnts();
        if (acnts.isEmpty()) {
            log.warn("  - [지정일 충전 스킵] 결제 가능한 계좌(빌링키) 없음 - mcustNo={}, reqSeq={}", t.getMcustNo(), t.getReqSeq());
            insertAutoChrgHis(t, null, null, 0, PROC_RST_FAIL, "NO_BILLKEY", "1순위 계좌 빌링키가 없습니다.");
            return RsvChrgResultDto.fail("NO_BILLKEY", "1순위 계좌 빌링키가 없습니다.");
        }

        int chargeAmt = t.getRsvChrgAmt(); // 자동충전과 달리 부족액 산정 없이 등록된 금액 그대로 사용

        CustInfoDto custInfo = rsvChargeBatchMapper.selectCustInfo(t.getMcustNo());
        String customerEmail = custInfo == null ? null : custInfo.getEmailAddr();
        String customerName = custInfo == null ? null : custInfo.getCustNm();

        // 1순위 → 2순위 순으로 토스 결제를 시도한다. 한 계좌라도 성공하면 그 계좌로 이후 단계(NICE 충전)를 진행한다.
        // 실패한 계좌마다 실패 이력을 남기고, 마지막 계좌까지 실패하면 그 실패를 결과로 돌려준다(고객 메시지는 최종 결과 1번만 나간다).
        // 결제 승인 타임아웃(CONN_ERROR)은 토스에서 결제가 됐을 수 있어 다른 계좌로 다시 결제하면 이중 결제가 되므로 넘어가지 않는다.
        RsvChargeTargetDto.ChargeAcnt acnt = null;
        JSONObject tossPayment = null;
        for (int i = 0; i < acnts.size(); i++) {
            RsvChargeTargetDto.ChargeAcnt candidate = acnts.get(i);
            boolean lastCandidate = i == acnts.size() - 1;
            // 토스 orderId 는 초 단위라 바로 이어지는 재시도와 겹칠 수 있어 재시도(2번째~)에는 순번을 붙인다
            String orderId = tossPaymentClient.makeOrderId(t) + (i == 0 ? "" : "_" + (i + 1));
            try {
                tossPayment = tossPaymentClient.requestTossBillingPayment(candidate.getBillKey(), candidate.getCustKey(), chargeAmt,
                        orderId, "예약충전", customerEmail, customerName);
                acnt = candidate;
                break;
            } catch (Exception e) {
                String errCd = e instanceof AutoChargeException ? ((AutoChargeException) e).getErrCd() : "BILLING_FAILED";
                log.warn("  - [지정일 충전 실패] mcustNo={}, reqSeq={}, acntSeq={}, amount={}, 사유={}",
                        t.getMcustNo(), t.getReqSeq(), candidate.getAcntSeq(), chargeAmt, e.getMessage());
                insertAutoChrgHis(t, candidate, null, chargeAmt, PROC_RST_FAIL, errCd, e.getMessage());
                if (lastCandidate || "CONN_ERROR".equals(errCd)) {
                    return RsvChrgResultDto.fail(errCd, e.getMessage());
                }
                log.warn("  - [지정일 충전] 다음 순위 계좌로 재시도 - mcustNo={}, reqSeq={}, 실패 acntSeq={}",
                        t.getMcustNo(), t.getReqSeq(), candidate.getAcntSeq());
            }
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
            insertAutoChrgHis(t, acnt, paymentKey, realChrgAmt, PROC_RST_FAIL, "NICE_FAIL", errMsg);
            return RsvChrgResultDto.fail("NICE_FAIL", errMsg);
        }

        log.info("  - [지정일 충전 성공] mcustNo={}, reqSeq={}, acntSeq={}, amount={}, paymentKey={}",
                t.getMcustNo(), t.getReqSeq(), acnt.getAcntSeq(), realChrgAmt, paymentKey);
        // 여기까지 오면 돈은 이미 결제/충전됨 - 이력 저장이 실패해도 고객에겐 "성공"이 맞다.
        // 예외를 그대로 던지면 루프에서 실패 메시지가 나가버리므로 여기서 잡고 성공으로 돌려준다.
        // (단 성공 이력이 없으면 중복방지에 안 걸려 재실행 시 다시 결제될 수 있음 - 반드시 확인해야 하는 상황이라 ERROR 로그)
        try {
            insertAutoChrgHis(t, acnt, paymentKey, realChrgAmt, PROC_RST_SUCCESS, null, null);
        } catch (Exception e) {
            log.error("  - [지정일 충전 성공했으나 이력 저장 실패] 재실행 시 중복 결제 주의 - mcustNo={}, reqSeq={}, amount={}, paymentKey={}",
                    t.getMcustNo(), t.getReqSeq(), realChrgAmt, paymentKey, e);
        }
        return RsvChrgResultDto.success(realChrgAmt);
    }

    /** 배치 결제 이력(AP_CUST_PNT_AUTO_CHRG_HIS) 등록. PEAAutoChargeServiceImpl.insertAutoChrgHis() 대응. */
    private void insertAutoChrgHis(RsvChargeTargetDto t, RsvChargeTargetDto.ChargeAcnt acnt, String paymentKey,
                                   int realChrgAmt, String procRstGbcd, String errCd, String errMsgCntn) {
        RsvChrgHisInsertDto his = new RsvChrgHisInsertDto();
        his.setMcustNo(t.getMcustNo());
        his.setTranTypeGbcd(TRAN_TYPE_CHRG);
        his.setReqSeq(t.getReqSeq());
        his.setPaymentKey(paymentKey);
        his.setRsvChrgMthdGbcd(RSV_CHRG_MTHD_SCHD);
        his.setRsvChrgPrdGbcd(t.getRsvChrgPridGbcd());
        his.setRsvChrgDluGbcd(t.getRsvChrgDluGbcd());
        his.setRsvBsicAmtGbcd(t.getRsvBsicAmtGbcd());
        his.setRealChrgAmt(PROC_RST_SUCCESS.equals(procRstGbcd) ? realChrgAmt : 0);
        // 결제를 시도한 계좌 정보. 결제 전에 막힌 경우(보유한도 초과/빌링키 없음)는 acnt 가 없어 1순위 계좌 정보를 남긴다.
        his.setAcntSeq(acnt != null ? acnt.getAcntSeq() : t.getPty1AcntSeq());
        his.setBankGbcd(acnt != null ? acnt.getBankGbcd() : t.getPty1BankGbcd());
        his.setAcntNo(acnt != null ? acnt.getAcntNo() : t.getPty1AcntNo());
        his.setProcRstGbcd(procRstGbcd);
        // ERR_CD 컬럼이 VARCHAR2(10) 이라 "BILLING_FAILED"(14자) 같은 실제 코드 문자열도 넘칠 수 있음
        // (ORA-12899 로 로컬 테스트 중 실제로 확인됨) - PEAAutoChargeServiceImpl 이 errMsgCntn 에 이미 쓰던
        // truncate() 패턴을 errCd 에도 그대로 적용해서 방어.
        his.setErrCd(tossPaymentClient.truncate(errCd, 10));
        his.setErrMsgCntn(tossPaymentClient.truncate(errMsgCntn, 300));
        rsvChargeBatchMapper.insertRsvChrgHis(his);
    }
}
