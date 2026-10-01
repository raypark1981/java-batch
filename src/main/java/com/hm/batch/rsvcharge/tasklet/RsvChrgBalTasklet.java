package com.hm.batch.rsvcharge.tasklet;

import com.hm.batch.rsvcharge.service.RsvChrgBalService;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

/** 금액부족 예약충전 배치 Tasklet. RsvChrgSchdTasklet 과 동일한 구조. */
@Component
public class RsvChrgBalTasklet implements Tasklet {

    private final RsvChrgBalService rsvChrgBalService;

    public RsvChrgBalTasklet(RsvChrgBalService rsvChrgBalService) {
        this.rsvChrgBalService = rsvChrgBalService;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        System.out.println("====================================");
        System.out.println("RsvChrgBal 배치 작업 시작");
        System.out.println("====================================");

        Map<String, Object> jobParams = chunkContext.getStepContext().getJobParameters();
        Object baseDt = jobParams.get("baseDt");
        if (baseDt != null) {
            rsvChrgBalService.processRsvChrgBalBatch(LocalDate.parse(String.valueOf(baseDt)));
        } else {
            rsvChrgBalService.processRsvChrgBalBatch();
        }

        System.out.println("====================================");
        System.out.println("RsvChrgBal 배치 작업 완료");
        System.out.println("====================================");

        return RepeatStatus.FINISHED;
    }
}
