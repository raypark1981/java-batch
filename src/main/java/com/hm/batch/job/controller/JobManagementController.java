package com.hm.batch.job.controller;

import com.hm.batch.job.dto.BatchJobInfoDto;
import com.hm.batch.job.dto.BatchJobListDto;
import com.hm.batch.job.dto.BatchJobRegisterDto;
import com.hm.batch.param.dto.BatchJobParamDto;
import com.hm.batch.param.service.BatchJobParamService;
import com.hm.batch.job.service.JobManagementService;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Step 1. Job 등록/조회 - 사용가이드의 "개발자가 배포한 배치 Job을 시스템에 등록" 화면 백엔드.
 *
 * ── 2026-09-08 캡처(작성자 박진수) 재현 ──
 * 확인:
 *   - @RestController @RequestMapping("/job")   ← 클래스 경로는 "/job"
 *   - 의존성은 전부 @Autowired 필드 주입 (생성자 주입 아님)
 *   - 의존성 6개: jobManagementService, paramService, applicationContext,
 *                 asyncJobLauncher(@Qualifier), jobExplorer, jobOperator
 *   - 엔드포인트: /available(GET), /refresh(POST), /register(POST), /list(GET), /{jobName}(GET), /update(PUT, 미캡처)
 *
 * TODO 미확인:
 *   - @PutMapping("/update") 이하 전체
 *   - asyncJobLauncher / jobOperator 를 실제로 쓰는 메서드 (아마 /update 아래 수동실행 계열)
 *   - applicationContext 사용처
 */
@RestController
@RequestMapping("/job")
public class JobManagementController {

    @Autowired
    private JobManagementService jobManagementService;

    @Autowired
    private BatchJobParamService paramService;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    @Qualifier("asyncJobLauncher")
    private JobLauncher asyncJobLauncher;

    @Autowired
    private JobExplorer jobExplorer;

    @Autowired
    private JobOperator jobOperator;

    /** 등록 가능한(=Batch Job Bean 으로 존재하는) Job 목록 + 등록 상태 */
    @GetMapping("/available")
    public Map<String, Object> getAvailableJobs() {
        return jobManagementService.getAvailableJobsWithStatus();
    }

    /** Job 목록 캐시 강제 갱신 후 재조회 */
    @PostMapping("/refresh")
    public Map<String, Object> refreshJobs() {
        jobManagementService.forceRefreshJobs();
        return jobManagementService.getAvailableJobsWithStatus();
    }

    /** 배치 Job 등록 (+ params 있으면 파라미터도 같이 등록) */
    @PostMapping("/register")
    public Map<String, Object> registerJob(@RequestBody BatchJobRegisterDto registerDto) {
        try {
            BatchJobInfoDto dto = new BatchJobInfoDto();
            dto.setJobName(registerDto.getJobName());
            dto.setBatchName(registerDto.getBatchName());
            // TODO 미확인: 나머지 필드 세팅 여부

            BatchJobInfoDto result = jobManagementService.registerJob(dto);

            if (registerDto.getParams() != null && !registerDto.getParams().isEmpty()) {
                for (BatchJobParamDto param : registerDto.getParams()) {
                    param.setJobName(result.getJobName());
                    paramService.addParam(param);
                }
            }

            return Map.of(
                    "success", true,
                    "message", "배치가 성공적으로 등록되었습니다.",
                    "jobId", result.getJobId(),
                    "jobName", result.getJobName()
            );
        } catch (Exception e) {
            e.printStackTrace();
            return Map.of(
                    "success", false,
                    "message", e.getMessage() != null ? e.getMessage() : "등록 실패"   // TODO 미확인: 캡처에서 문구 끝 잘림
            );
        }
    }

    /** 등록된 Job 전체 목록 */
    @GetMapping("/list")
    public Map<String, Object> getAllJobs() {
        List<BatchJobListDto> jobs = jobManagementService.getJobList(jobExplorer);
        return Map.of("success", true, "count", jobs.size(), "jobs", jobs);
    }

    /** Job 이름으로 단건 조회 */
    @GetMapping("/{jobName}")
    public BatchJobInfoDto getJob(@PathVariable String jobName) {
        return jobManagementService.getJobByName(jobName);
    }

    // TODO 미확인: @PutMapping("/update") 이하 - 다음 캡처 필요
    //             (jobOperator / asyncJobLauncher / applicationContext 사용처가 여기일 가능성)
}
