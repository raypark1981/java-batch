package com.hm.batch.rsvcharge.tasklet;

import com.hm.batch.rsvcharge.service.RsvChrgSchdService;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

/**
 * 지정일 예약충전 배치 Tasklet.
 * 2026-09-30 재구성: 캡처된 BatADBDelExpyVdoTasklet 구조(Tasklet 은 서비스 호출만 하고,
 * 실제 로직은 Service 에 둔다)에 맞춰 RsvChargeBatchJobConfig 안 인라인 람다에서 분리함.
 */
@Component
public class RsvChrgSchdTasklet implements Tasklet {

    private final RsvChrgSchdService rsvChrgSchdService;

    public RsvChrgSchdTasklet(RsvChrgSchdService rsvChrgSchdService) {
        this.rsvChrgSchdService = rsvChrgSchdService;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        System.out.println("====================================");
        System.out.println("RsvChrgSchd 배치 작업 시작");
        System.out.println("====================================");

        // baseDt 잡 파라미터가 있으면 그 날짜로, 없으면 서비스가 오늘 날짜로 처리
        Map<String, Object> jobParams = chunkContext.getStepContext().getJobParameters();
        Object baseDt = jobParams.get("baseDt");
        if (baseDt != null) {
            rsvChrgSchdService.processRsvChrgSchdBatch(LocalDate.parse(String.valueOf(baseDt)));
        } else {
            rsvChrgSchdService.processRsvChrgSchdBatch();
        }

        System.out.println("====================================");
        System.out.println("RsvChrgSchd 배치 작업 완료");
        System.out.println("====================================");

        return RepeatStatus.FINISHED;
    }
}
