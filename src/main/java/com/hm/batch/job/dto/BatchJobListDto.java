package com.hm.batch.job.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * Job 목록 화면 1행. jobManagementService.getJobList(jobExplorer) 가 반환.
 *
 * jobExplorer 를 인자로 받는 걸 보면, 등록정보(DB) + 최근 실행상태(BATCH_JOB_EXECUTION)를
 * 합쳐서 목록을 만드는 것으로 추정.
 *
 * TODO 미확인: 실제 필드. 아래는 사용가이드/화면 근거 추정.
 */
@Getter
@Setter
public class BatchJobListDto {

    private Long jobId;
    private String jobName;
    private String batchName;
    private String lastStatus;   // 최근 실행 상태 (RUNNING/SUCCESS/FAILED) - 추정
    // TODO 미확인: 담당자, 스케줄 유무, 마지막 실행시각 등
}
