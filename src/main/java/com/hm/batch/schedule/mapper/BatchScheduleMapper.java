package com.hm.batch.schedule.mapper;

import com.hm.batch.schedule.dto.BatchScheduleDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 스케줄 메타 테이블 CRUD. (SchedulerService 가 주입받아 사용 - 캡처에서 scheduleMapper 로 확인)
 *
 * 테이블: BATCH_SCHEDULE (hmbatch 자체 스키마). 2026-09-29 에 XML 채움 (동작 확인용, 실제 회사
 * 테이블/컬럼명과 같은지는 TODO 미확인).
 */
@Mapper
public interface BatchScheduleMapper {

    /** 스케줄 이름 중복 체크 (registerSchedule) */
    boolean existsScheduleName(String scheduleName);

    /** 스케줄 메타 INSERT */
    int insert(BatchScheduleDto dto);

    /** 스케줄 메타 UPDATE (updateSchedule) */
    int update(BatchScheduleDto dto);

    /** 상태 변경 (pause/resume/delete → PAUSED/ACTIVE/DELETED) */
    int updateStatus(@Param("scheduleName") String scheduleName, @Param("status") String status);

    /** 전체 목록 */
    List<BatchScheduleDto> selectAll();

    /** Job 이름별 스케줄 목록 */
    List<BatchScheduleDto> selectByJobName(String jobName);

    /** 스케줄 이름으로 단건 */
    BatchScheduleDto selectByScheduleName(String scheduleName);
}
