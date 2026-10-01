package com.hm.batch.param.service;

import com.hm.batch.param.dto.BatchJobParamDto;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Step 2. 파라미터 등록/수정/조회. (BatchJobParamController, JobManagementController 가 호출)
 *
 * 캡처에서 확인된 메서드: getParams(jobName), addParam(dto), updateParam(dto)
 * TODO 미확인: deleteParam 유무, mapper/테이블, 내부 구현
 */
@Service
public class BatchJobParamService {

    /** Job 별 파라미터 목록 */
    public List<BatchJobParamDto> getParams(String jobName) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }

    /** 파라미터 추가 */
    public void addParam(BatchJobParamDto dto) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }

    /** 파라미터 수정 */
    public void updateParam(BatchJobParamDto dto) {
        throw new UnsupportedOperationException("TODO: 구현 캡처 필요");
    }
}
