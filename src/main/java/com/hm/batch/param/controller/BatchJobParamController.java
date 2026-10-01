package com.hm.batch.param.controller;

import com.hm.batch.param.dto.BatchJobParamDto;
import com.hm.batch.param.service.BatchJobParamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Step 2. 파라미터 등록/수정/조회. (2026-09-09 캡처, 작성자 박진수)
 *
 * 확인:
 *   - @RestController @RequestMapping("/job/params")   ← 경로 추정(캡처 흐림)
 *   - @Autowired private BatchJobParamService paramService;
 *   - GET /{jobName} 조회, POST /{jobName} 추가, PUT /{paramId} 수정
 *   - 응답 Map.of(...) 직접 조립, 예외 메서드 안 try/catch
 *
 * TODO 미확인: 클래스 @RequestMapping 정확한 경로, DELETE 엔드포인트 유무, 응답 message 문구 전체
 */
@RestController
@RequestMapping("/job/params")
public class BatchJobParamController {

    @Autowired
    private BatchJobParamService paramService;

    /** Job 별 파라미터 조회 */
    @GetMapping("/{jobName}")
    public Map<String, Object> getParams(@PathVariable String jobName) {
        try {
            List<BatchJobParamDto> params = paramService.getParams(jobName);
            return Map.of("success", true, "params", params);
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    /** 파라미터 등록 */
    @PostMapping("/{jobName}")
    public Map<String, Object> addParam(@PathVariable String jobName, @RequestBody BatchJobParamDto dto) {
        try {
            dto.setJobName(jobName);
            paramService.addParam(dto);
            return Map.of("success", true, "message", "파라미터가 추가되었습니다.");
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    /** 파라미터 수정 */
    @PutMapping("/{paramId}")
    public Map<String, Object> updateParam(@PathVariable Long paramId, @RequestBody BatchJobParamDto dto) {
        try {
            dto.setParamId(paramId);
            paramService.updateParam(dto);
            return Map.of("success", true, "message", "파라미터가 수정되었습니다.");
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }
}
