package com.hm.batch.rsvcharge.config;

import com.hm.batch.listener.BatchExecutionLogListener;
import com.hm.batch.rsvcharge.tasklet.RsvChrgSchdTasklet;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 지정일 예약충전 - Job/Step 빈 정의. (2026-09-30, BatADBDelExpyVdoJobConfig 구조 참고해서 재구성)
 * 실제 처리 로직은 RsvChrgSchdTasklet → RsvChrgSchdService 로 이어짐.
 */
@Configuration
public class RsvChrgSchdJobConfig {

    private final JobBuilderFactory jobBuilderFactory;
    private final StepBuilderFactory stepBuilderFactory;
    private final RsvChrgSchdTasklet rsvChrgSchdTasklet;

    public RsvChrgSchdJobConfig(JobBuilderFactory jobBuilderFactory,
                                StepBuilderFactory stepBuilderFactory,
                                RsvChrgSchdTasklet rsvChrgSchdTasklet) {
        this.jobBuilderFactory = jobBuilderFactory;
        this.stepBuilderFactory = stepBuilderFactory;
        this.rsvChrgSchdTasklet = rsvChrgSchdTasklet;
    }

    @Bean(name = "batRsvChrgSchdJob")
    public Job batRsvChrgSchdJob(BatchExecutionLogListener batchExecutionLogListener) {
        return jobBuilderFactory.get("batRsvChrgSchdJob")
                .listener(batchExecutionLogListener)
                .start(rsvChrgSchdStep())
                .build();
    }

    @Bean
    public Step rsvChrgSchdStep() {
        return stepBuilderFactory.get("rsvChrgSchdStep")
                .tasklet(rsvChrgSchdTasklet)
                .build();
    }
}
