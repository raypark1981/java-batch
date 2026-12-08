-- 로컬 도커 오라클 전용. MMALL 계정(또는 SYS)으로 1회 실행.
-- 예약충전 대상 수집 쿼리가 CU_CUST_INF.CUST_JOIN_STAT_GBCD('01'=정상, '06'=탈퇴)를 본다.
-- 기존 행은 DEFAULT 로 '01' 이 채워진다. CU_CUST_INF 는 java-goods-legacy 와 같이 쓰는 테이블.
ALTER TABLE MMALL.CU_CUST_INF ADD (CUST_JOIN_STAT_GBCD VARCHAR2(2) DEFAULT '01' NOT NULL);
