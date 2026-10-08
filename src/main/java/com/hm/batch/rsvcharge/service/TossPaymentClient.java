package com.hm.batch.rsvcharge.service;

import com.hm.batch.rsvcharge.dto.RsvChargeTargetDto;
import com.hm.batch.rsvcharge.exception.AutoChargeException;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * 토스 빌링결제/취소 + NICE 포인트 충전 호출부.
 * RsvChrgSchdService/RsvChrgBalService 가 완전히 동일하게 가지고 있던 코드를 공통 클래스로 뺀 것
 * (rsvcharge 는 캡처 영역이 아니라 직접 설계한 예시 배치라 중복 제거 가능 - 메서드 이름/시그니처는
 * java-goods-legacy PEAAutoChargeServiceImpl 참고해서 그대로 맞춤).
 */
@Component
public class TossPaymentClient {

    private static final Logger log = LoggerFactory.getLogger(TossPaymentClient.class);

    private static final String TOSS_API_HOST_PROP   = "TOSS_BILLING.API_HOST";
    private static final String TOSS_API_HOST_DEFAULT = "https://api.tosspayments.com";
    private static final String BILLING_PAYMENT_PATH = "/v1/billing/";
    private static final String PAYMENT_PATH         = "/v1/payments/";
    private static final String TOSS_SECRET_KEY_PROP = "TOSS_BILLING.SECRET_KEY";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    @Autowired
    private Environment env;

    /**
     * application-local.yml(또는 운영 환경변수/외부 설정파일)에서 읽음.
     * 2026-10-02: secretKey 와 동일하게 소스에 하드코딩하지 않고 설정에서 불러오도록 변경.
     */
    private String tossApiHost() {
        return env.getProperty(TOSS_API_HOST_PROP, TOSS_API_HOST_DEFAULT);
    }

    public String makeOrderId(RsvChargeTargetDto t) {
        return "RSV_CHARGE_" + t.getMcustNo() + "_" + t.getReqSeq() + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    }

    /**
     * 토스 빌링키 자동결제 요청. PEAAutoChargeServiceImpl.requestTossBillingPayment() 와 동일 구조
     * (파라미터만 VO 대신 원자값으로 직접 받음 - 배치엔 PEAAutoChargeReq.Charge 같은 요청 DTO가 없어서).
     * 참조: https://docs.tosspayments.com/guides/v2/billing/integration-api
     */
    public JSONObject requestTossBillingPayment(String billKey, String customerKey, int chargeAmt,
                                                 String orderId, String orderName,
                                                 String customerEmail, String customerName) throws Exception {
        if (billKey == null || billKey.isEmpty()) {
            throw new IllegalStateException("토스 빌링키가 없습니다.");
        }
        if (customerKey == null || customerKey.isEmpty()) {
            throw new IllegalStateException("토스 customerKey가 없습니다.");
        }

        String secretKey = env.getProperty(TOSS_SECRET_KEY_PROP);
        if (secretKey == null || secretKey.isEmpty()) {
            throw new IllegalStateException("토스 시크릿키 설정(" + TOSS_SECRET_KEY_PROP + ")가 설정되지 않았습니다.");
        }

        JSONObject requestBody = new JSONObject();
        requestBody.put("customerKey", customerKey);
        requestBody.put("amount", chargeAmt);
        requestBody.put("orderId", orderId);
        requestBody.put("orderName", orderName == null || orderName.isEmpty() ? "예약충전" : orderName);
        requestBody.put("customerEmail", customerEmail);
        requestBody.put("customerName", customerName);

        String encodedBillKey = URLEncoder.encode(billKey, StandardCharsets.UTF_8);
        JSONObject responseBody = postJson(tossApiHost() + BILLING_PAYMENT_PATH + encodedBillKey, secretKey, requestBody);

        int statusCode = (Integer) responseBody.get("statusCode");
        if (statusCode != 200) {
            log.error("토스 빌링 결제 실패 - status: {}, body: {}", statusCode, responseBody);
            throw new IllegalStateException("토스 빌링 결제에 실패했습니다.");
        }

        log.info("토스 빌링 결제 완료 - orderId: {}", orderId);
        return responseBody;
    }

    /** 토스 결제 취소 요청. PEAAutoChargeServiceImpl.requestTossPaymentCancel() 과 동일. */
    public JSONObject requestTossPaymentCancel(String paymentKey, String cancelReason) throws Exception {
        String secretKey = env.getProperty(TOSS_SECRET_KEY_PROP);
        if (secretKey == null || secretKey.isEmpty()) {
            throw new IllegalStateException("토스 시크릿키 설정(" + TOSS_SECRET_KEY_PROP + ")가 설정되지 않았습니다.");
        }

        JSONObject requestBody = new JSONObject();
        requestBody.put("cancelReason", cancelReason == null || cancelReason.isEmpty() ? "예약충전 결제 취소" : cancelReason);

        String encodedPaymentKey = URLEncoder.encode(paymentKey, StandardCharsets.UTF_8);
        JSONObject responseBody = postJson(tossApiHost() + PAYMENT_PATH + encodedPaymentKey + "/cancel", secretKey, requestBody);

        int statusCode = (Integer) responseBody.get("statusCode");
        if (statusCode != 200) {
            log.error("토스 결제 취소 실패 - paymentKey: {}, status: {}, body: {}", paymentKey, statusCode, responseBody);
            throw new IllegalStateException("토스 결제 취소에 실패했습니다.");
        }

        log.info("토스 결제 취소 완료 - paymentKey: {}", paymentKey);
        return responseBody;
    }

    /**
     * NICE 웹소켓 포인트 충전 요청. PEAAutoChargeServiceImpl.requestNiceCharge() 와 동일하게
     * 아직 미구현 스텁 (회사 NICE 충전 함수로 교체 예정 - 원본도 스텁 상태였음).
     *
     * @return 충전 성공 여부 (true=성공, false=실패)
     */
    public boolean requestNiceCharge(String mcustNo, int chargeAmt) {
        // TODO 회사 NICE 충전 함수로 교체 필요
        return true;
    }

    /**
     * 토스 API에 HTTP POST 요청을 보내고 JSON 응답을 파싱하여 반환한다.
     * PEAAutoChargeServiceImpl.postJson() 을 그대로 가져옴 (json-simple 사용, 이름/시그니처 동일).
     */
    private JSONObject postJson(String urlStr, String secretKey, JSONObject requestBody) throws Exception {
        String auth = Base64.getEncoder().encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(urlStr))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Basic " + auth)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody.toJSONString(), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            log.error("토스 API 연결 실패 - url: {}", urlStr, e);
            throw new AutoChargeException("CONN_ERROR", "토스 서버와 통신 중 오류가 발생했습니다. (" + e.getMessage() + ")", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("토스 API 요청이 중단됨 - url: {}", urlStr, e);
            throw new AutoChargeException("CONN_ERROR", "토스 서버 요청이 중단되었습니다. (" + e.getMessage() + ")", e);
        }

        JSONObject responseBody = (JSONObject) new JSONParser().parse(response.body());
        responseBody.put("statusCode", response.statusCode());
        return responseBody;
    }

    /** PEAAutoChargeServiceImpl.truncate() 그대로. */
    public String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
