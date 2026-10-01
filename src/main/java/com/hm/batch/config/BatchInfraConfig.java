package com.hm.batch.config;

import org.springframework.batch.core.configuration.JobRegistry;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.support.SimpleJobLauncher;
import org.springframework.batch.core.launch.support.SimpleJobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

/**
 * JobManagementController / BatchQuartzJob 가 필요로 하는 배치 인프라 빈.
 *
 * 회사 소스엔 config/ 에 *AsyncConfig 같은 클래스가 따로 있는 것으로 보이나(탭에서 확인) 아직 미캡처라,
 * 여기서 부팅에 필요한 최소한만 재현한다.
 *
 * TODO 미확인: 실제 asyncJobLauncher / jobOperator 정의 위치와 설정값 (스레드풀 크기 등)
 */
@Configuration
public class BatchInfraConfig {

    /** 컨트롤러가 @Qualifier("asyncJobLauncher") 로 주입받는 비동기 실행기 */
    @Bean
    public JobLauncher asyncJobLauncher(JobRepository jobRepository) throws Exception {
        SimpleJobLauncher launcher = new SimpleJobLauncher();
        launcher.setJobRepository(jobRepository);
        launcher.setTaskExecutor(new SimpleAsyncTaskExecutor("async-batch-"));
        launcher.afterPropertiesSet();
        return launcher;
    }

    /** 실행 중 Job 중지/재시작 등 운영 조작용 (JobManagementController 의 /update 계열에서 쓸 것으로 추정) */
    @Bean
    public JobOperator jobOperator(JobLauncher jobLauncher,
                                   JobRepository jobRepository,
                                   JobRegistry jobRegistry,
                                   JobExplorer jobExplorer) throws Exception {
        SimpleJobOperator operator = new SimpleJobOperator();
        operator.setJobLauncher(jobLauncher);
        operator.setJobRepository(jobRepository);
        operator.setJobRegistry(jobRegistry);
        operator.setJobExplorer(jobExplorer);
        operator.afterPropertiesSet();
        return operator;
    }
}
