package com.hm.batch.listener;

import com.hm.batch.listener.mapper.BatchExecHisMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * Step 4. 배치 실행이력 기록. (사용가이드: RUNNING/SUCCESS/FAILED, 소요시간, 실행방식 MANUAL/SCHEDULER)
 *
 * example/job/ExampleJobLoggingListener 가 "로그만 남기는 축소판"이었다면, 이 클래스는 그 자리에
 * 실제로 들어갈 걸로 추정되는 버전 - BATCH_EXEC_HIS 테이블에 실제로 INSERT/UPDATE 한다.
 * 회사 실제 BatchExecutionLogListener 는 아직 캡처 안 됨 - 이건 "프로그램이 실제로 돌아가게"
 * 만들기 위해 2026-09-29 에 채운 것 (동작 검증용, 캡처 확정 아님).
 *
 * Job 정의 시 .listener(이 빈) 으로 등록해서 쓴다 (ExampleJobConfig, RsvChargeBatchJobConfig 참고).
 *
 * TODO 미확인: 실패 시 Teams webhook 알림 호출이 이 리스너 안에 있는지, 별도 클래스(job/webhook)인지.
 */
@Component
public class BatchExecutionLogListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(BatchExecutionLogListener.class);

    @Autowired
    private BatchExecHisMapper execHisMapper;

    @Override
    public void beforeJob(JobExecution jobExecution) {
        String jobName = jobExecution.getJobInstance().getJobName();
        // BatchQuartzJob 이 넣어주는 triggeredBy=SCHEDULER, 수동실행(HTTP)은 없으면 MANUAL 로 간주
        String execType = jobExecution.getJobParameters().getString("triggeredBy");
        if (execType == null) {
            execType = "MANUAL";
        }

        execHisMapper.insertStart(jobExecution.getId(), jobName, execType);

        log.info("==== [배치 시작] job={}, executionId={}, execType={}, params={}",
                jobName, jobExecution.getId(), execType, jobExecution.getJobParameters());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        String jobName = jobExecution.getJobInstance().getJobName();

        Date start = jobExecution.getStartTime();
        Date end = jobExecution.getEndTime() != null ? jobExecution.getEndTime() : new Date();
        long elapsedMs = end.getTime() - start.getTime();

        List<Throwable> failures = jobExecution.getAllFailureExceptions();
        String errorMsg = failures.isEmpty() ? null : String.valueOf(failures.get(0).getMessage());
        if (errorMsg != null && errorMsg.length() > 900) {
            errorMsg = errorMsg.substring(0, 900); // ERROR_MSG VARCHAR2(1000) 방어
        }

        execHisMapper.updateFinish(jobExecution.getId(), jobExecution.getStatus().toString(), elapsedMs, errorMsg);

        log.info("==== [배치 종료] job={}, status={}, exitCode={}, 소요={}ms",
                jobName, jobExecution.getStatus(), jobExecution.getExitStatus().getExitCode(), elapsedMs);
    }
}
