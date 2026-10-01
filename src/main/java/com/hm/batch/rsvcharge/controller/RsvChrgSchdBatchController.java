package com.hm.batch.rsvcharge.controller;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 지정일 예약충전 배치 - 수동 실행용. 별도 화면 없이 Postman 등에서 URL 한 번 호출하는 방식.
 * (2026-09-30, BatADBDelExpyVdoBatchController 캡처 구조 그대로 재현)
 *
 * POST http://localhost:8081/batch/rsvcharge/schd/run
 * POST http://localhost:8081/batch/rsvcharge/schd/run?baseDt=2026-09-07   (특정 날짜로 테스트)
 *
 * baseDt 는 캡처 근거 없음 - 특정 날짜로 재실행/테스트하기 위해 추가한 파라미터.
 * 안 넘기면 RsvChrgSchdTasklet 이 오늘 날짜로 처리한다 (운영 자동실행은 이렇게 안 넘김).
 */
@RestController
@RequestMapping("/batch/rsvcharge/schd")
public class RsvChrgSchdBatchController {

    private final JobLauncher asyncJobLauncher;
    private final Job batRsvChrgSchdJob;

    public RsvChrgSchdBatchController(@Qualifier("asyncJobLauncher") JobLauncher asyncJobLauncher,
                                      @Qualifier("batRsvChrgSchdJob") Job batRsvChrgSchdJob) {
        this.asyncJobLauncher = asyncJobLauncher;
        this.batRsvChrgSchdJob = batRsvChrgSchdJob;
    }

    @PostMapping("/run")
    public String run(@RequestParam(required = false) String baseDt) {
        try {
            JobParametersBuilder builder = new JobParametersBuilder()
                    .addLong("timestamp", System.currentTimeMillis())
                    .addString("executeTime", LocalDateTime.now().toString());

            if (baseDt != null && !baseDt.isBlank()) {
                builder.addString("baseDt", baseDt); // yyyy-MM-dd 형식. RsvChrgSchdTasklet 이 LocalDate.parse() 로 읽음
            }

            JobParameters jobParameters = builder.toJobParameters();
            asyncJobLauncher.run(batRsvChrgSchdJob, jobParameters);

            return "batRsvChrgSchd 배치 작업이 시작되었습니다." + (baseDt != null ? " (baseDt=" + baseDt + ")" : "");
        } catch (Exception e) {
            e.printStackTrace();
            return "배치 실행 실패: " + e.getMessage();
        }
    }
}
