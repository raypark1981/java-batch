package com.hm.batch.schedule.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hm.batch.job.mapper.BatchJobInfoMapper;
import com.hm.batch.schedule.dto.BatchScheduleDto;
import com.hm.batch.schedule.job.BatchQuartzJob;
import com.hm.batch.schedule.mapper.BatchScheduleMapper;
import org.quartz.CronScheduleBuilder;
import org.quartz.CronTrigger;
import org.quartz.JobBuilder;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * ★ Quartz 스케줄 등록/수정/제어의 실제 구현. (2026-09-09 캡처, 작성자 박진수)
 *
 * 여기가 BatchQuartzJob 의 짝:
 *   - registerSchedule : JobBuilder.newJob(BatchQuartzJob.class) 로 JobDetail 생성 + CronTrigger 생성
 *                        → scheduler.scheduleJob(jobDetail, trigger)
 *   - Job 이름/파라미터는 JobDataMap 에 담아 넘김 → BatchQuartzJob.execute() 에서 꺼내 씀
 *   - 스케줄 그룹은 전부 "BATCH_GROUP"
 *   - 상태(ACTIVE/PAUSED/DELETED)는 Quartz 조작 + scheduleMapper.updateStatus 로 메타 테이블에도 반영
 *
 * 캡처 판독:
 *   - registerSchedule / updateSchedule / pauseSchedule 은 Quartz 호출부까지 명확
 *   - resumeSchedule / deleteSchedule 은 pause 패턴에서 유추 (analogy)
 *   - 유효성 검증부(jobInfoMapper.existsJobName 등)는 사진이 흐려 조건 방향 불확실 → TODO
 */
@Service
public class SchedulerService {

    private static final Logger log = LoggerFactory.getLogger(SchedulerService.class);

    private static final String GROUP = "BATCH_GROUP";

    @Autowired
    private Scheduler scheduler;              // Spring Boot starter-quartz 가 제공

    @Autowired
    private BatchScheduleMapper scheduleMapper;

    @Autowired
    private BatchJobInfoMapper jobInfoMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ────────────────────────────────────────────────────────────────
    // 등록
    // ────────────────────────────────────────────────────────────────

    @Transactional
    public String registerSchedule(BatchScheduleDto dto) {
        try {
            // 유효성 검증 (TODO 미확인: 사진 흐림 - 조건/문구 추정)
            if (dto.getScheduleName() == null || dto.getScheduleName().trim().isEmpty()) {
                throw new RuntimeException("스케줄 이름은 필수입니다.");
            }
            if (dto.getJobName() == null || dto.getJobName().trim().isEmpty()) {
                throw new RuntimeException("Job 이름은 필수입니다.");
            }
            if (!jobInfoMapper.existsJobName(dto.getJobName())) {
                throw new RuntimeException("존재하지 않는 Job 입니다: " + dto.getJobName());
            }
            if (scheduleMapper.existsScheduleName(dto.getScheduleName())) {
                throw new RuntimeException("이미 존재하는 스케줄 이름입니다: " + dto.getScheduleName());
            }

            scheduleMapper.insert(dto);

            JobDataMap jobDataMap = new JobDataMap();
            jobDataMap.put("jobName", dto.getJobName());
            if (dto.getParamMap() != null && !dto.getParamMap().isEmpty()) {
                String paramJson = objectMapper.writeValueAsString(dto.getParamMap());
                jobDataMap.put("paramJson", paramJson);
            }

            JobDetail jobDetail = JobBuilder.newJob(BatchQuartzJob.class)
                    .withIdentity(dto.getScheduleName(), GROUP)
                    .usingJobData(jobDataMap)
                    .storeDurably()
                    .build();

            CronTrigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(dto.getScheduleName(), GROUP)
                    .withSchedule(CronScheduleBuilder.cronSchedule(dto.getCronExpression()))
                    .build();

            scheduler.scheduleJob(jobDetail, trigger);

            return "스케줄 등록 성공: " + dto.getScheduleName();
        } catch (Exception e) {
            throw new RuntimeException("스케줄 등록 실패: " + e.getMessage(), e);
        }
    }

    // ────────────────────────────────────────────────────────────────
    // 수정 (cron/설명 변경 → 트리거 rescheduleJob)
    // ────────────────────────────────────────────────────────────────

    @Transactional
    public String updateSchedule(String scheduleName, String cronExpression, String description,
                                 String chgpId, String chgpIp) {
        try {
            String name = scheduleName == null ? null : scheduleName.trim();

            BatchScheduleDto dto = new BatchScheduleDto();
            dto.setScheduleName(name);
            dto.setCronExpression(cronExpression);
            dto.setDescription(description);
            dto.setChgpId(chgpId);
            dto.setChgpIp(chgpIp);
            scheduleMapper.update(dto);

            TriggerKey triggerKey = TriggerKey.triggerKey(name, GROUP);
            CronTrigger newTrigger = TriggerBuilder.newTrigger()
                    .withIdentity(triggerKey)
                    .withSchedule(CronScheduleBuilder.cronSchedule(cronExpression))
                    .build();

            scheduler.rescheduleJob(triggerKey, newTrigger);

            return "스케줄 수정 성공: " + name;
        } catch (SchedulerException e) {
            throw new RuntimeException("스케줄 수정 실패: " + e.getMessage(), e);
        }
    }

    // ────────────────────────────────────────────────────────────────
    // 일시정지 / 재시작 / 삭제
    // ────────────────────────────────────────────────────────────────

    @Transactional
    public String pauseSchedule(String scheduleName) {
        try {
            String name = scheduleName;
            scheduler.pauseJob(JobKey.jobKey(name, GROUP));
            scheduleMapper.updateStatus(name, "PAUSED");
            return "스케줄 일시정지 성공: " + name;
        } catch (SchedulerException e) {
            throw new RuntimeException("스케줄 일시정지 실패: " + e.getMessage(), e);
        }
    }

    @Transactional
    public String resumeSchedule(String scheduleName) {
        try {
            String name = scheduleName.trim();
            scheduler.resumeJob(JobKey.jobKey(name, GROUP));
            scheduleMapper.updateStatus(name, "ACTIVE");
            return "스케줄 재시작 성공: " + name;
        } catch (SchedulerException e) {
            throw new RuntimeException("스케줄 재시작 실패: " + e.getMessage(), e);
        }
    }

    /**
     * 삭제. 원본에 디버깅 로그가 잔뜩 들어있음(박진수) — trigger/job 키 불일치로 삭제가 안 되던 걸 추적하던 흔적.
     *
     * 2026-09-29 수정: triggerKey 를 registerSchedule 과 똑같이 "name"(scheduleName) 으로 맞춤.
     * 원래 캡처는 `name + "_trigger"` 로 찾고 있었는데, registerSchedule 은 트리거를
     * `withIdentity(dto.getScheduleName(), GROUP)` 로 "_trigger" 접미사 없이 만들기 때문에
     * 그대로 두면 삭제할 때 트리거를 못 찾아서(checkExists=false) 실제로 안 지워진다 - 아마 원본에서도
     * 겪고 있었을 버그(그래서 디버깅 로그가 저렇게 많이 남아있었던 것으로 추정). 실제 동작을 위해 일치시킴.
     * TODO 미확인: 원본 회사 소스가 실제로 이 버그를 갖고 있는지, 아니면 다른 방식으로 고쳐져 있는지 재확인 필요.
     */
    @Transactional
    public String deleteSchedule(String scheduleName) {
        try {
            String name = scheduleName.trim();

            TriggerKey triggerKey = TriggerKey.triggerKey(name, GROUP);
            JobKey jobKey = JobKey.jobKey(name, GROUP);

            log.info("[삭제 시도] name={} triggerKey={} jobKey={}", name, triggerKey, jobKey);
            log.info("[삭제 전 상태확인] isStarted={} isShutdown={}", scheduler.isStarted(), scheduler.isShutdown());
            log.info("[삭제 전] instanceId={}", scheduler.getSchedulerInstanceId());

            boolean triggerExistsBefore = scheduler.checkExists(triggerKey);
            boolean jobExistsBefore = scheduler.checkExists(jobKey);
            log.info("[삭제 전 존재여부] trigger={} / job={}", triggerExistsBefore, jobExistsBefore);

            boolean triggerDeleted = scheduler.unscheduleJob(triggerKey);
            boolean jobDeleted = scheduler.deleteJob(jobKey);
            log.info("[삭제 결과] triggerDeleted={} / jobDeleted={}", triggerDeleted, jobDeleted);

            scheduleMapper.updateStatus(name, "DELETED");
            return "스케줄 삭제: " + name;
        } catch (SchedulerException e) {
            throw new RuntimeException("스케줄 삭제 실패: " + e.getMessage(), e);
        }
    }

    // ────────────────────────────────────────────────────────────────
    // 조회 (메타 테이블)
    // ────────────────────────────────────────────────────────────────

    public List<BatchScheduleDto> getAllSchedules() {
        return scheduleMapper.selectAll();
    }

    public List<BatchScheduleDto> getSchedulesByJobName(String jobName) {
        return scheduleMapper.selectByJobName(jobName);
    }

    public BatchScheduleDto getScheduleByName(String scheduleName) {
        return scheduleMapper.selectByScheduleName(scheduleName);
    }
}
