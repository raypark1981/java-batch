package com.hm.batch.schedule.service;

import com.hm.batch.schedule.dto.BatchScheduleChangeReqDto;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 스케줄 사용/미사용 변경 요청 + 결재(승인/반려). (BatchScheduleChangeReqController 가 호출)
 *
 * 캡처에서 확인된 메서드 시그니처만. 내부 TODO.
 *
 * TODO 미확인:
 *   - approve(...) 인자 (캡처 잘림 - reqId, chgpId, chgpIp, comment 정도로 추정)
 *   - reject(...) 마지막 인자 (body.get("re...") - rejectReason? )
 *   - 재제출 시 version 증가 로직 위치
 */
@Service
public class BatchScheduleChangeReqService {

    /** 변경 요청 등록 (PENDING 생성) */
    public void request(BatchScheduleChangeReqDto dto) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }

    /** 승인 → 실제 스케줄 사용/미사용 처리 실행. TODO 미확인: 인자 캡처 잘림 */
    public void approve(Long reqId, String chgpId, String chgpIp, String comment) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }

    /** 반려. TODO 미확인: 마지막 인자(body.get("re...")) 캡처 잘림 */
    public void reject(Long reqId, String chgpId, String chgpIp, String comment, String rejectReason) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }

    /** 전체 변경요청 목록 */
    public List<BatchScheduleChangeReqDto> getAll() {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }

    /** 스케줄 이름별 변경요청 이력 */
    public List<BatchScheduleChangeReqDto> getByScheduleName(String scheduleName) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }

    /** 스케줄 이름별 현재 대기(PENDING) 중인 변경요청 1건 */
    public BatchScheduleChangeReqDto getPendingByScheduleName(String scheduleName) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }
}
