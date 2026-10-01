package com.hm.batch.rsvcharge.mapper;

import com.hm.batch.rsvcharge.dto.CustInfoDto;
import com.hm.batch.rsvcharge.dto.RsvChargeTargetDto;
import com.hm.batch.rsvcharge.dto.RsvChrgHisInsertDto;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 예약충전 배치 수집 쿼리. 실제 SQL은 mapper/rsvcharge/RsvChargeBatchMapper.xml 에 있음.
 * 파라미터는 Map 하나로 통일 - 현재 쓰는 키: "baseDt" (java.time.LocalDate, 실행기준일).
 */
@Mapper
public interface RsvChargeBatchMapper {

    /** 지정일(RSV_CHRG_MTHD_GBCD='02') 예약충전 - 오늘 실행 대상 */
    List<RsvChargeTargetDto> selectRsvChrgTargetBySchedule(Map<String, Object> params);

    /** 금액부족(RSV_CHRG_MTHD_GBCD='01') 예약충전 - 오늘 실행 대상 */
    List<RsvChargeTargetDto> selectRsvChrgTargetByBalance(Map<String, Object> params);

    /** 모니터링용: 지정일인데 유효 주기/일 조합이 아닌 행 (로그 경고용) */
    List<Map<String, Object>> selectInvalidScheduleCombos(Map<String, Object> params);

    /** 토스 빌링 결제 요청에 쓸 고객 표시정보(이름/이메일) 조회. CU_CUST_INF에 행 없으면 null. */
    CustInfoDto selectCustInfo(String mcustNo);

    /** 배치 결제 이력(AP_CUST_PNT_AUTO_CHRG_HIS) 등록. */
    void insertRsvChrgHis(RsvChrgHisInsertDto rsvChrgHisInsertDto);
}
