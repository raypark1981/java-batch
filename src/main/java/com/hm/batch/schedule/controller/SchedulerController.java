package com.hm.batch.schedule.controller;

import com.hm.batch.schedule.dto.BatchScheduleDto;
import com.hm.batch.schedule.service.SchedulerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * Step 3. 스케줄 등록/수정/일시정지/재시작/삭제/조회. (2026-09-09 캡처, 작성자 박진수)
 *
 * 확인:
 *   - @RestController @RequestMapping("/schedule")
 *   - @Autowired private SchedulerService schedulerService;
 *   - 응답 전부 Map.of(...) 직접 조립, 예외는 메서드 안 try/catch(Exception) + "…실패: " + e.getMessage()
 *   - 등록: request.getRemoteAddr() → dto.setRgstIp / 수정: → chgpIp
 *
 * TODO 미확인:
 *   - updateSchedule 서비스 호출 인자 뒷부분 잘림 (dto.g...)
 *   - register/update 응답 message 문구 전체 (잘림)
 */
@RestController
@RequestMapping("/schedule")
public class SchedulerController {

    @Autowired
    private SchedulerService schedulerService;

    @PostMapping("/register")
    public Map<String, Object> registerSchedule(@RequestBody BatchScheduleDto dto, HttpServletRequest request) {
        try {
            dto.setRgstIp(request.getRemoteAddr());
            String message = schedulerService.registerSchedule(dto);
            return Map.of("success", true, "message", message);
        } catch (Exception e) {
            return Map.of("success", false, "message", "스케줄 등록 실패: " + e.getMessage());
        }
    }

    @PostMapping("/update")
    public Map<String, Object> updateSchedule(@RequestBody BatchScheduleDto dto, HttpServletRequest request) {
        try {
            String chgpIp = request.getRemoteAddr();
            String message = schedulerService.updateSchedule(
                    dto.getScheduleName(), dto.getCronExpression(), dto.getDescription(),
                    dto.getChgpId(), chgpIp);   // 2026-09-09 SchedulerService 캡처로 인자 확정 (scheduleName,cron,desc,chgpId,chgpIp)
            return Map.of("success", true, "message", message);
        } catch (Exception e) {
            return Map.of("success", false, "message", "스케줄 수정 실패: " + e.getMessage());
        }
    }

    @PostMapping("/pause")
    public Map<String, Object> pauseSchedule(@RequestBody BatchScheduleDto dto) {
        try {
            String message = schedulerService.pauseSchedule(dto.getScheduleName());
            return Map.of("success", true, "message", message);
        } catch (Exception e) {
            return Map.of("success", false, "message", "스케줄 일시정지 실패: " + e.getMessage());
        }
    }

    @PostMapping("/resume")
    public Map<String, Object> resumeSchedule(@RequestBody BatchScheduleDto dto) {
        try {
            String message = schedulerService.resumeSchedule(dto.getScheduleName());
            return Map.of("success", true, "message", message);
        } catch (Exception e) {
            return Map.of("success", false, "message", "스케줄 재시작 실패: " + e.getMessage());
        }
    }

    @PostMapping("/delete")
    public Map<String, Object> deleteSchedule(@RequestBody BatchScheduleDto dto) {
        try {
            String message = schedulerService.deleteSchedule(dto.getScheduleName());
            return Map.of("success", true, "message", message);
        } catch (Exception e) {
            return Map.of("success", false, "message", "스케줄 삭제 실패: " + e.getMessage());
        }
    }

    @GetMapping("/list")
    public Map<String, Object> getAllSchedules() {
        List<BatchScheduleDto> schedules = schedulerService.getAllSchedules();
        return Map.of("schedules", schedules);
    }

    @GetMapping("/list/{jobName}")
    public Map<String, Object> getSchedulesByJobName(@PathVariable String jobName) {
        List<BatchScheduleDto> schedules = schedulerService.getSchedulesByJobName(jobName);
        return Map.of("jobName", jobName, "schedules", schedules);
    }

    @GetMapping("/{scheduleName}")
    public BatchScheduleDto getSchedule(@PathVariable String scheduleName) {
        return schedulerService.getScheduleByName(scheduleName);
    }
}
