package com.hm.batch.job.dto;

import com.hm.batch.param.dto.BatchJobParamDto;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Job 등록 화면에서 넘어오는 요청 바디. (@RequestBody 로 받음)
 *
 * 확인된 필드(캡처 근거): jobName, batchName, params(List&lt;BatchJobParamDto&gt;)
 * TODO 미확인: 사용가이드 Step1 나머지 입력항목(업무구분/담당자/설명/부서/Teams채널) 필드명
 */
@Getter
@Setter
public class BatchJobRegisterDto {

    private String jobName;
    private String batchName;

    /** 파라미터도 같이 등록하는 경우 (없으면 null/빈 리스트) */
    private List<BatchJobParamDto> params;
}
