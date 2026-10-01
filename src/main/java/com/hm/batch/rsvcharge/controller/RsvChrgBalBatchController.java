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
 * 금액부족 예약충전 배치 - 수동 실행용. RsvChrgSchdBatchController 와 동일한 구조.
 *
 * POST http://localhost:8081/batch/rsvcharge/bal/run
 * POST http://localhost:8081/batch/rsvcharge/bal/run?baseDt=2026-09-07
 */
@RestController
@RequestMapping("/batch/rsvcharge/bal")
public class RsvChrgBalBatchController {

    private final JobLauncher asyncJobLauncher;
    private final Job batRsvChrgBalJob;

    public RsvChrgBalBatchController(@Qualifier("asyncJobLauncher") JobLauncher asyncJobLauncher,
                                     @Qualifier("batRsvChrgBalJob") Job batRsvChrgBalJob) {
        this.asyncJobLauncher = asyncJobLauncher;
        this.batRsvChrgBalJob = batRsvChrgBalJob;
    }

    @PostMapping("/run")
    public String run(@RequestParam(required = false) String baseDt) {
        try {
            JobParametersBuilder builder = new JobParametersBuilder()
                    .addLong("timestamp", System.currentTimeMillis())
                    .addString("executeTime", LocalDateTime.now().toString());

            if (baseDt != null && !baseDt.isBlank()) {
                builder.addString("baseDt", baseDt);
            }

            JobParameters jobParameters = builder.toJobParameters();
            asyncJobLauncher.run(batRsvChrgBalJob, jobParameters);

            return "batRsvChrgBal 배치 작업이 시작되었습니다." + (baseDt != null ? " (baseDt=" + baseDt + ")" : "");
        } catch (Exception e) {
            e.printStackTrace();
            return "배치 실행 실패: " + e.getMessage();
        }
    }
}
