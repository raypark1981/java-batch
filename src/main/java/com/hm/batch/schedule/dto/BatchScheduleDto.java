package com.hm.batch.schedule.dto;

import lombok.Data;

import java.util.Map;

/**
 * Step 3. 스케줄 1건. (SchedulerController 요청/응답 공용 DTO)
 *
 * ── 2026-09-09 캡처(작성자 박진수) 그대로 ── @Data
 *
 * 목록 조회 시 pendingReq* 는 "승인 대기 중인 사용/미사용 변경요청"을 조인해서 같이 내려줌.
 */
@Data
public class BatchScheduleDto {

    private Long scheduleId;
    private String scheduleName;
    private String jobName;
    private String cronExpression;
    private String description;
    private String status;              // ACTIVE / PAUSED / DELETED
    private String rgstId;
    private String rgstIp;
    private String regDtm;
    private String chgpId;
    private String chgpIp;
    private String chgDtm;

    // 승인 대기 사용/미사용 변경요청 정보 (목록 조회 시 조인)
    private String pendingReqId;
    private String pendingReqType;      // ACTIVATE / DEACTIVATE
    private String pendingReqReason;
    private String pendingRequestedBy;

    // 스케줄 등록 시 파라미터. (Quartz JobDataMap 에 저장)
    private Map<String, String> paramMap;
}
