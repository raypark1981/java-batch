package com.hm.batch.schedule.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * 스케줄 "사용/미사용 변경 요청" 1건. (BatchScheduleChangeReqController)
 *
 * 사용가이드의 결재 워크플로(PENDING → APPROVED / REJECTED, 반려 시 재제출 버전 증가)에 대응.
 * changereq 패키지가 아니라 job/schedule 하위에 있음.
 *
 * 확인된 필드(캡처 근거): rgstId (setRgstId), rgstIp (setRgstIp)
 * TODO 미확인: reqId, scheduleName, 요청구분(사용/미사용), status, comment, 재제출 version 등
 */
@Getter
@Setter
public class BatchScheduleChangeReqDto {

    private Long reqId;               // 변경요청 ID (approve/{reqId}, reject/{reqId} 의 PathVariable)
    private String scheduleName;      // 대상 스케줄
    private String reqType;           // 사용/미사용 구분 (TODO 미확인)
    private String status;            // PENDING / APPROVED / REJECTED (TODO 미확인)
    private String comment;           // 요청/반려 사유 (TODO 미확인)

    private String rgstId;            // 요청자 ID (session userId)
    private String rgstIp;            // 요청자 IP
    private String chgpId;            // 처리자(결재자) ID
    private String chgpIp;            // 처리자 IP
}
