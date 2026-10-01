package com.hm.batch.schedule.controller;

import com.hm.batch.schedule.dto.BatchScheduleChangeReqDto;
import com.hm.batch.schedule.service.BatchScheduleChangeReqService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;

/**
 * 스케줄 사용/미사용 "변경 요청 → 결재(승인/반려)" 워크플로. (2026-09-09 캡처, 작성자 박진수)
 *
 * 확인:
 *   - @RestController @RequestMapping("/schedule/change")
 *   - @Autowired private BatchScheduleChangeReqService changeReqService;
 *   - 요청자/결재자 정보는 session.getAttribute("userId") + request.getRemoteAddr() 로 채움
 *   - 엔드포인트: /request(POST), /approve/{reqId}(POST), /reject/{reqId}(POST),
 *                /all(GET), /list/{scheduleName}(GET), /pending/{scheduleName}(GET)
 *
 * TODO 미확인:
 *   - approve() 본문 (캡처가 String chgpId = session.getAttribute("userId") 에서 잘림)
 *   - reject() 마지막 인자 body.get("re...")  (rejectReason 으로 추정)
 *   - /request 응답 message 문구 전체
 */
@RestController
@RequestMapping("/schedule/change")
public class BatchScheduleChangeReqController {

    @Autowired
    private BatchScheduleChangeReqService changeReqService;

    /** 사용/미사용 변경 요청 등록 */
    @PostMapping("/request")
    public Map<String, Object> request(@RequestBody BatchScheduleChangeReqDto dto,
                                       HttpSession session,
                                       HttpServletRequest request) {
        try {
            dto.setRgstId((String) session.getAttribute("userId"));
            dto.setRgstIp(request.getRemoteAddr());
            changeReqService.request(dto);
            return Map.of("success", true, "message", "변경 요청이 등록되었습니다.");  // TODO 미확인: 문구 잘림
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    /** 승인 (실제 사용/미사용 처리 실행) */
    @PostMapping("/approve/{reqId}")
    public Map<String, Object> approve(@PathVariable Long reqId,
                                       @RequestBody Map<String, String> body,
                                       HttpSession session,
                                       HttpServletRequest request) {
        try {
            String chgpId = (String) session.getAttribute("userId");
            String chgpIp = request.getRemoteAddr();
            // TODO 미확인: 캡처 잘림. 아래 호출은 reject() 패턴에서 유추한 추정.
            changeReqService.approve(reqId, chgpId, chgpIp, body.get("comment"));
            return Map.of("success", true, "message", "승인 처리되었습니다.");  // TODO 미확인
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    /** 반려 */
    @PostMapping("/reject/{reqId}")
    public Map<String, Object> reject(@PathVariable Long reqId,
                                      @RequestBody Map<String, String> body,
                                      HttpSession session,
                                      HttpServletRequest request) {
        try {
            String chgpId = (String) session.getAttribute("userId");
            String chgpIp = request.getRemoteAddr();
            changeReqService.reject(reqId, chgpId, chgpIp, body.get("comment"),
                    body.get("rejectReason"));   // TODO 미확인: 실제 key 캡처 잘림 (body.get("re..."))
            return Map.of("success", true, "message", "반려 처리되었습니다.");
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    @GetMapping("/all")
    public List<BatchScheduleChangeReqDto> all() {
        return changeReqService.getAll();
    }

    @GetMapping("/list/{scheduleName}")
    public List<BatchScheduleChangeReqDto> byScheduleName(@PathVariable String scheduleName) {
        return changeReqService.getByScheduleName(scheduleName);
    }

    @GetMapping("/pending/{scheduleName}")
    public BatchScheduleChangeReqDto pendingByScheduleName(@PathVariable String scheduleName) {
        return changeReqService.getPendingByScheduleName(scheduleName);
    }
}
