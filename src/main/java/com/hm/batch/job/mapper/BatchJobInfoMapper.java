package com.hm.batch.job.mapper;

import com.hm.batch.job.dto.BatchJobInfoDto;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 배치 Job 마스터 CRUD. (SchedulerService 가 jobInfoMapper 로 주입받아 Job 존재 여부 확인 -
 * 캡처 근거, 흐릿. 나머지 메서드는 JobManagementService 실제 동작을 위해 이번에 채움)
 *
 * 테이블: BATCH_JOB_INFO (hmbatch 자체 스키마 - JOB_ID, JOB_NAME, BATCH_NAME, REG_DTM)
 * TODO 미확인: 실제 회사 테이블명/컬럼이 이거랑 같은지. 여긴 동작을 위해 만든 것.
 */
@Mapper
public interface BatchJobInfoMapper {

    /** 등록된(=배포된) Job 이름인지 */
    boolean existsJobName(String jobName);

    /** 신규 등록. JOB_ID 는 시퀀스로 채번돼서 dto 에 다시 채워짐 (selectKey) */
    void insert(BatchJobInfoDto dto);

    /** Job 이름으로 단건 조회 */
    BatchJobInfoDto selectByJobName(String jobName);

    /** 전체 목록 */
    List<BatchJobInfoDto> selectAll();
}
