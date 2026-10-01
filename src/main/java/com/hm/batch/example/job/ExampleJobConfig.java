package com.hm.batch.example.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.SimpleJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

import java.util.Map;

/**
 * 학습용 예제 배치 Job.  (회사 소스 캡처 근거 없음 — Spring Batch 감 잡기용)
 *
 * 구조:
 *   Job  exampleHelloJob
 *    ├─ Step exampleGreetingStep : jobParameters 로 받은 message 를 로그로 출력 (Tasklet)
 *    └─ Step exampleWorkStep     : 0.5초씩 5번 "일하는 척" + fail=true 면 강제 예외 (Tasklet)
 *
 * Tasklet 방식 = Step 안에서 코드 한 덩어리를 실행하는 가장 단순한 형태.
 * (대량 데이터를 N건씩 끊어 처리하려면 Chunk 방식: ItemReader→ItemProcessor→ItemWriter)
 *
 * 실행은 ExampleJobController 의 REST API 로 트리거한다.
 * (application.yml 의 spring.batch.job.enabled=false 라서 앱 부팅 시 자동 실행 안 됨)
 */
@Configuration
public class ExampleJobConfig {

    private static final Logger log = LoggerFactory.getLogger(ExampleJobConfig.class);

    /** @EnableBatchProcessing 이 자동 등록해주는 빌더 팩토리 (Spring Batch 4.x 방식) */
    private final JobBuilderFactory jobBuilderFactory;
    private final StepBuilderFactory stepBuilderFactory;

    public ExampleJobConfig(JobBuilderFactory jobBuilderFactory, StepBuilderFactory stepBuilderFactory) {
        this.jobBuilderFactory = jobBuilderFactory;
        this.stepBuilderFactory = stepBuilderFactory;
    }

    // ────────────────────────────────────────────────────────────────
    // Job
    // ────────────────────────────────────────────────────────────────

    @Bean
    public Job exampleHelloJob(ExampleJobLoggingListener loggingListener) {
        return jobBuilderFactory.get("exampleHelloJob")   // ← 이 이름이 Job Bean 이름. 사용가이드 Step1의 "Job 이름"과 같은 개념
                .listener(loggingListener)                 // JobExecutionListener : 시작/종료 훅 (회사의 BatchExecutionLogListener 역할)
                .start(exampleGreetingStep())
                .next(exampleWorkStep())
                .build();
    }

    // ────────────────────────────────────────────────────────────────
    // Step 1 : 인사 출력
    // ────────────────────────────────────────────────────────────────

    @Bean
    public Step exampleGreetingStep() {
        return stepBuilderFactory.get("exampleGreetingStep")
                .tasklet((contribution, chunkContext) -> {
                    Map<String, Object> params = chunkContext.getStepContext().getJobParameters();
                    Object message = params.getOrDefault("message", "Hello Batch");
                    log.info(">>> [exampleGreetingStep] message = {}", message);
                    return RepeatStatus.FINISHED;
                })
                .build();
    }

    // ────────────────────────────────────────────────────────────────
    // Step 2 : 일하는 척 + 선택적 강제 실패
    // ────────────────────────────────────────────────────────────────

    @Bean
    public Step exampleWorkStep() {
        return stepBuilderFactory.get("exampleWorkStep")
                .tasklet((contribution, chunkContext) -> {
                    Map<String, Object> params = chunkContext.getStepContext().getJobParameters();
                    boolean fail = "true".equalsIgnoreCase(String.valueOf(params.get("fail")));

                    int total = 5;
                    for (int i = 1; i <= total; i++) {
                        Thread.sleep(500L);
                        log.info(">>> [exampleWorkStep] {}/{} 처리 중...", i, total);
                        contribution.incrementWriteCount(1);   // BATCH_STEP_EXECUTION.WRITE_COUNT 에 반영됨
                    }

                    if (fail) {
                        throw new IllegalStateException("fail=true 파라미터 때문에 강제 실패시킴 (FAILED 상태 확인용)");
                    }
                    return RepeatStatus.FINISHED;
                })
                .build();
    }

    // ────────────────────────────────────────────────────────────────
    // 예제 전용 비동기 JobLauncher
    //   기본 JobLauncher 는 동기 실행이라 HTTP 요청이 배치 끝날 때까지 안 돌아옴.
    //   사용가이드의 "실행 요청에 즉시 응답 + 백그라운드 실행"을 재현하려고 별도로 둔다.
    // ────────────────────────────────────────────────────────────────

    @Bean
    public JobLauncher exampleJobLauncher(JobRepository jobRepository) throws Exception {
        SimpleJobLauncher launcher = new SimpleJobLauncher();
        launcher.setJobRepository(jobRepository);
        launcher.setTaskExecutor(new SimpleAsyncTaskExecutor("example-batch-"));
        launcher.afterPropertiesSet();
        return launcher;
    }
}
