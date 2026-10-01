package com.hm.batch.example.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * Job 시작 전 / 종료 후에 끼어드는 훅.
 * 회사 소스의 BatchExecutionLogListener 가 하는 일(RUNNING/SUCCESS/FAILED, 소요시간 기록)의 축소판.
 *
 * 실제 회사 버전은 여기서 자체 실행이력 테이블(execution 패키지로 추정)에 INSERT/UPDATE 하고,
 * 실패 시 webhook 으로 Teams 알림을 보낼 것으로 추정된다.
 * 여기서는 로그만 남긴다. (Spring Batch 는 BATCH_JOB_EXECUTION 에 상태를 자동으로 기록해줌)
 */
@Component
public class ExampleJobLoggingListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(ExampleJobLoggingListener.class);

    @Override
    public void beforeJob(JobExecution jobExecution) {
        log.info("==== [배치 시작] job={}, executionId={}, params={}",
                jobExecution.getJobInstance().getJobName(),
                jobExecution.getId(),
                jobExecution.getJobParameters());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        Date start = jobExecution.getStartTime();
        Date end = jobExecution.getEndTime() != null ? jobExecution.getEndTime() : new Date();
        long elapsedMs = end.getTime() - start.getTime();

        log.info("==== [배치 종료] job={}, status={}, exitCode={}, 소요={}ms",
                jobExecution.getJobInstance().getJobName(),
                jobExecution.getStatus(),
                jobExecution.getExitStatus().getExitCode(),
                elapsedMs);
    }
}
