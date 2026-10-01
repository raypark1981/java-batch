package com.hm.batch.rsvcharge.config;

import com.hm.batch.listener.BatchExecutionLogListener;
import com.hm.batch.rsvcharge.tasklet.RsvChrgBalTasklet;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 금액부족 예약충전 - Job/Step 빈 정의. RsvChrgSchdJobConfig 와 동일한 구조. */
@Configuration
public class RsvChrgBalJobConfig {

    private final JobBuilderFactory jobBuilderFactory;
    private final StepBuilderFactory stepBuilderFactory;
    private final RsvChrgBalTasklet rsvChrgBalTasklet;

    public RsvChrgBalJobConfig(JobBuilderFactory jobBuilderFactory,
                               StepBuilderFactory stepBuilderFactory,
                               RsvChrgBalTasklet rsvChrgBalTasklet) {
        this.jobBuilderFactory = jobBuilderFactory;
        this.stepBuilderFactory = stepBuilderFactory;
        this.rsvChrgBalTasklet = rsvChrgBalTasklet;
    }

    @Bean(name = "batRsvChrgBalJob")
    public Job batRsvChrgBalJob(BatchExecutionLogListener batchExecutionLogListener) {
        return jobBuilderFactory.get("batRsvChrgBalJob")
                .listener(batchExecutionLogListener)
                .start(rsvChrgBalStep())
                .build();
    }

    @Bean
    public Step rsvChrgBalStep() {
        return stepBuilderFactory.get("rsvChrgBalStep")
                .tasklet(rsvChrgBalTasklet)
                .build();
    }
}
