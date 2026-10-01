package com.hm.batch.param.dto;

import lombok.Data;

/**
 * Step 2. 파라미터 등록 - 배치 실행 시 외부에서 넘길 값의 정의.
 *
 * 확인된 것(캡처 근거): setJobName(...), setParamId(...) 존재 (BatchJobParamController)
 * TODO 미확인: 나머지 필드명. 아래는 사용가이드 Step2 표 근거 추정.
 */
@Data
public class BatchJobParamDto {

    private Long paramId;          // updateParam 의 PathVariable
    private String jobName;
    private String paramKey;       // TODO 미확인: 실제 필드명 (paramKey / key / paramName ?)
    private String defaultValue;   // TODO 미확인
    private String requiredYn;     // TODO 미확인 (Y/N)
    private String description;     // TODO 미확인
}
