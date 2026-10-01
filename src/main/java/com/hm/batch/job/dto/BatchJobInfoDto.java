package com.hm.batch.job.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * 등록된 배치 Job 1건의 정보. (DB의 배치 Job 마스터 테이블 한 행에 대응할 것으로 추정)
 *
 * 확인된 필드(캡처의 get/set 호출 근거): jobId, jobName, batchName
 * TODO 미확인: 업무구분, 담당자(사번/이름/이메일), 배치설명, 부서명, Teams채널 등
 *             사용가이드 Step1 입력항목이 여기 다 들어갈 것으로 추정 - 실제 DTO 캡처 필요
 */
@Getter
@Setter
public class BatchJobInfoDto {

    private Long jobId;
    private String jobName;    // Spring Batch Job Bean 이름과 동일해야 함
    private String batchName;  // 화면 표시용 한글 배치명
}
