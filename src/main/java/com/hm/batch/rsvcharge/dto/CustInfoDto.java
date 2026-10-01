package com.hm.batch.rsvcharge.dto;

import lombok.Data;

/**
 * 토스 빌링 결제 요청 시 필요한 고객 표시정보 (MMALL.CU_CUST_INF 조회 결과).
 * 자동충전(java-goods-legacy PEAAutoChargeReq.Charge)과 달리 배치는 요청자가 없으므로
 * customerEmail/customerName을 파라미터로 받지 않고 이 DTO로 직접 조회해서 채운다.
 */
@Data
public class CustInfoDto {

    private String custNm;     // 고객명
    private String emailAddr;  // 이메일주소
}
