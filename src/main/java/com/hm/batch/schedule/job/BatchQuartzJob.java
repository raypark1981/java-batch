package com.hm.batch.schedule.job;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * ★ Quartz → Spring Batch 연결부. (2026-09-08 캡처, 작성자 박진수)
 *
 * Quartz 스케줄러가 cron 시간이 되면 이 클래스의 execute() 를 호출한다.
 * 여기서 하는 일:
 *   1. Quartz JobDataMap 에서 "jobName" 을 꺼냄 (= 실행할 Spring Batch Job Bean 이름)
 *   2. applicationContext.getBean(jobName) 으로 Spring Batch Job 빈을 찾음
 *   3. JobParameters 를 조립 (timestamp, executeTime, triggeredBy=SCHEDULER, scheduleName + paramJson 풀어서 추가)
 *   4. jobLauncher.run(batchJob, params) 로 배치 실행   ← ★ 캡처에서 이 줄은 잘렸지만 흐름상 확정
 *
 * 즉 "Quartz는 언제, Spring Batch는 무엇을" 을 이 클래스가 잇는다.
 * 스케줄 등록(JobDetail + Trigger 생성)은 SchedulerController 쪽에서 함 (아직 미캡처).
 *
 * TODO 미확인:
 *   - try 블록 뒷부분 (jobLauncher.run(...) 호출 + catch 처리, 실패 시 로깅/알림)
 *   - jobLauncher 가 @Qualifier 없이 주입됨 → 컨트롤러의 asyncJobLauncher 와 다른 빈인지(동기?) 확인 필요
 *   - @DisallowConcurrentExecution 같은 어노테이션 유무 (캡처 상단 잘림)
 */
@Component
public class BatchQuartzJob implements Job {

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    private ApplicationContext applicationContext;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobDataMap jobDataMap = context.getJobDetail().getJobDataMap();
        String jobName = jobDataMap.getString("jobName");

        try {
            System.out.println("[Quartz] 스케줄 실행: " + context.getJobDetail().getKey().getName());
            System.out.println("[Quartz] 배치 Job: " + jobName);

            org.springframework.batch.core.Job batchJob =
                    (org.springframework.batch.core.Job) applicationContext.getBean(jobName);

            JobParametersBuilder builder = new JobParametersBuilder()
                    .addLong("timestamp", System.currentTimeMillis())
                    .addString("executeTime", LocalDateTime.now().toString())
                    .addString("triggeredBy", "SCHEDULER")
                    .addString("scheduleName", context.getJobDetail().getKey().getName());

            // JobDataMap에서 파라미터 JSON 꺼내서 추가
            String paramJson = jobDataMap.getString("paramJson");
            if (paramJson != null && !paramJson.isBlank()) {
                Map<String, String> paramMap = objectMapper.readValue(
                        paramJson, new TypeReference<Map<String, String>>() {});
                paramMap.forEach((k, v) -> {
                    if (v != null && !v.isBlank()) {
                        builder.addString(k, v);
                    }
                });
            }

            // ── 이하 캡처 잘림. 흐름상 아래처럼 배치를 실행할 것 ──
            jobLauncher.run(batchJob, builder.toJobParameters());   // TODO 미확인: 실제 코드로 교체 필요

        } catch (Exception e) {
            // TODO 미확인: 실제 예외 처리 (로깅 / 상태기록 / Teams 알림?)
            e.printStackTrace();
            throw new JobExecutionException(e);
        }
    }
}
