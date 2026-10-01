package com.hm.batch.listener.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 배치 실행이력. 테이블: BATCH_EXEC_HIS (hmbatch 자체 스키마).
 *
 * Spring Batch 자체 메타(BATCH_JOB_EXECUTION 등)와 별개로, 회사 자체 실행이력 테이블을
 * 하나 더 두는 것으로 추정(사용가이드 Step4: RUNNING/SUCCESS/FAILED, 소요시간, 실행방식 MANUAL/SCHEDULER).
 * SPRING_JOB_EXECUTION_ID 로 Spring Batch 자체 실행(JobExecution.getId())과 1:1 매칭한다.
 *
 * TODO 미확인: 실제 회사 테이블명/컬럼. 여긴 동작을 위해 만든 것 (BatchExecutionLogListener 참고).
 */
@Mapper
public interface BatchExecHisMapper {

    /** Job 시작 시 RUNNING 행 생성 */
    void insertStart(@Param("springJobExecutionId") long springJobExecutionId,
                     @Param("jobName") String jobName,
                     @Param("execType") String execType);

    /** Job 종료 시 최종 상태/소요시간/에러메시지 갱신 */
    void updateFinish(@Param("springJobExecutionId") long springJobExecutionId,
                      @Param("status") String status,
                      @Param("elapsedMs") long elapsedMs,
                      @Param("errorMsg") String errorMsg);
}
