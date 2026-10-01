package com.hm.batch.example.job;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 예제 배치 Job 을 HTTP 로 트리거 / 조회하는 컨트롤러. (학습용)
 *
 * 실행:   POST http://localhost:8081/example/jobs/exampleHelloJob/run
 *         POST .../run?message=안녕배치
 *         POST .../run?fail=true              (FAILED 상태 만들어보기)
 * 이력:   GET  http://localhost:8081/example/jobs/exampleHelloJob/executions
 *
 * 회사 시스템의 JobManagementController(수동 실행 버튼) + 실행이력 화면의 축소판.
 */
@RestController
public class ExampleJobController {

    private final JobLauncher exampleJobLauncher;   // 비동기 (ExampleJobConfig 에서 정의)
    private final Job exampleHelloJob;
    private final JobExplorer jobExplorer;          // BATCH_* 테이블 조회용 (스프링이 자동 등록)

    public ExampleJobController(@Qualifier("exampleJobLauncher") JobLauncher exampleJobLauncher,
                                Job exampleHelloJob,
                                JobExplorer jobExplorer) {
        this.exampleJobLauncher = exampleJobLauncher;
        this.exampleHelloJob = exampleHelloJob;
        this.jobExplorer = jobExplorer;
    }

    // GET/POST 둘 다 허용 → 브라우저 주소창에 URL 만 쳐도 실행됨 (학습 편의)
    @RequestMapping(value = "/example/jobs/exampleHelloJob/run", method = {RequestMethod.GET, RequestMethod.POST})
    public Map<String, Object> run(@RequestParam(defaultValue = "Hello Batch") String message,
                                   @RequestParam(defaultValue = "false") boolean fail) throws Exception {

        JobParameters params = new JobParametersBuilder()
                .addString("message", message)
                .addString("fail", String.valueOf(fail))
                // run.id : 매 실행마다 다른 값을 넣어야 "이미 실행된 파라미터"로 막히지 않고 재실행됨
                .addLong("run.id", System.currentTimeMillis())
                .toJobParameters();

        JobExecution exec = exampleJobLauncher.run(exampleHelloJob, params);

            Map<String, Object> res = new LinkedHashMap<>();
        res.put("jobExecutionId", exec.getId());
        res.put("status", exec.getStatus().toString());   // 비동기라 보통 STARTED 로 즉시 반환됨
        res.put("check", "GET /example/jobs/exampleHelloJob/executions 로 최종 상태(COMPLETED/FAILED) 확인");
        return res;
    }

    @GetMapping("/example/jobs/exampleHelloJob/executions")
    public List<Map<String, Object>> executions() {
        List<Map<String, Object>> out = new ArrayList<>();

        jobExplorer.getJobInstances("exampleHelloJob", 0, 20).forEach(instance ->
                jobExplorer.getJobExecutions(instance).forEach(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("jobExecutionId", e.getId());
                    m.put("status", e.getStatus().toString());
                    m.put("exitCode", e.getExitStatus().getExitCode());
                    m.put("startTime", String.valueOf(e.getStartTime()));
                    m.put("endTime", String.valueOf(e.getEndTime()));
                    m.put("params", e.getJobParameters().toString());
                    out.add(m);
                }));

        return out;
    }
}
