package com.hm.batch.job.service;

import com.hm.batch.job.dto.BatchJobInfoDto;
import com.hm.batch.job.dto.BatchJobListDto;
import com.hm.batch.job.mapper.BatchJobInfoMapper;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Job 등록/조회 비즈니스 로직. (JobManagementController 가 호출)
 *
 * 캡처에서 확인된 메서드 시그니처를 실제로 채운 것 (2026-09-29, "프로그램이 실제로 돌게" 요청 반영).
 * "등록 가능한 Job" = 이 애플리케이션에 Spring Batch Job 빈으로 올라와 있는 것 전부
 * (Map&lt;String, Job&gt; 을 스프링이 bean 이름 = Job 이름으로 자동 주입해줌).
 * "등록됨" = BATCH_JOB_INFO 테이블(hmbatch 자체 스키마)에 행이 있다는 뜻.
 *
 * TODO 미확인: job/service/ 실제 클래스 캡처 필요 (인터페이스+Impl 분리인지, 단일 클래스인지 포함).
 *             BATCH_JOB_INFO 테이블/컬럼도 실제 회사 것과 같은지 미확인 - 동작 검증용으로 만든 것.
 */
@Service
public class JobManagementService {

    @Autowired
    private BatchJobInfoMapper jobInfoMapper;

    /** 스프링이 컨텍스트에 있는 Job 빈을 전부 이 Map 에 담아 자동 주입해준다 (key = bean 이름 = Job 이름) */
    @Autowired
    private Map<String, Job> jobBeans;

    /** 등록 가능한 Job 목록 + 등록 상태 */
    public Map<String, Object> getAvailableJobsWithStatus() {
        List<Map<String, Object>> jobs = new ArrayList<>();
        for (String jobName : jobBeans.keySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("jobName", jobName);
            row.put("registered", jobInfoMapper.existsJobName(jobName) ? "Y" : "N");
            jobs.add(row);
        }
        return Map.of("success", true, "jobs", jobs);
    }

    /**
     * Job 목록 캐시 강제 갱신. Job 빈은 스프링 컨텍스트가 애초에 다 들고 있어서
     * 이 애플리케이션 구조에선 갱신할 캐시가 없음 (no-op).
     * TODO 미확인: 실제 회사 소스는 뭘 "갱신"하는지 (JobRegistry 재스캔? 별도 캐시?)
     */
    public void forceRefreshJobs() {
        // no-op
    }

    /** Job 등록 → 등록 결과(jobId 채번된) 반환 */
    public BatchJobInfoDto registerJob(BatchJobInfoDto dto) {
        if (dto.getJobName() == null || dto.getJobName().isBlank()) {
            throw new IllegalArgumentException("Job 이름은 필수입니다.");
        }
        if (!jobBeans.containsKey(dto.getJobName())) {
            // 사용가이드: "Job 이름은 Spring Batch Job Bean 이름과 정확히 일치해야 함"
            throw new IllegalStateException("Spring Batch Job Bean 으로 존재하지 않는 이름입니다: " + dto.getJobName());
        }
        if (jobInfoMapper.existsJobName(dto.getJobName())) {
            throw new IllegalStateException("이미 등록된 Job 입니다: " + dto.getJobName());
        }
        jobInfoMapper.insert(dto); // insert 후 dto.jobId 가 채워짐 (selectKey)
        return dto;
    }

    /** 등록된 Job 목록 (JobExplorer 로 최근 실행상태 조합) */
    public List<BatchJobListDto> getJobList(JobExplorer jobExplorer) {
        List<BatchJobListDto> result = new ArrayList<>();
        for (BatchJobInfoDto info : jobInfoMapper.selectAll()) {
            BatchJobListDto row = new BatchJobListDto();
            row.setJobId(info.getJobId());
            row.setJobName(info.getJobName());
            row.setBatchName(info.getBatchName());

            List<JobInstance> instances = jobExplorer.getJobInstances(info.getJobName(), 0, 1);
            if (!instances.isEmpty()) {
                List<JobExecution> executions = jobExplorer.getJobExecutions(instances.get(0));
                if (!executions.isEmpty()) {
                    row.setLastStatus(executions.get(0).getStatus().toString()); // 가장 최근 실행 1건의 상태
                }
            }
            result.add(row);
        }
        return result;
    }

    /** Job 이름으로 단건 조회 */
    public BatchJobInfoDto getJobByName(String jobName) {
        return jobInfoMapper.selectByJobName(jobName);
    }
}
