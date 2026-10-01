package com.hm.batch.example;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 로컬에서 앱이 정상 부팅됐는지 브라우저로 눈으로 확인하기 위한 임시 샘플 컨트롤러.
 * 실제 회사 소스 캡처에 있던 클래스가 아니라 학습용으로 추가한 것 → 필요 없으면 지워도 됨.
 *
 * 확인:  http://localhost:8081/         → 상태 JSON
 *        http://localhost:8081/ping     → "pong"
 */
@RestController
public class ExampleController {

    @GetMapping("/")
    public Map<String, Object> index() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app", "hmbatch");
        body.put("status", "UP");
        body.put("time", LocalDateTime.now().toString());
        body.put("hint", "Quartz 스케줄/수동 실행 API로 배치를 트리거한다 (spring.batch.job.enabled=false)");
        return body;
    }

    @GetMapping("/ping")
    public String ping() {
        return "pong";
    }
}
