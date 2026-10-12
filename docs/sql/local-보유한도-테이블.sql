-- =====================================================================
-- 로컬 전용: 예약충전 배치 보유한도 체크용 최소 테이블 (2026-10-12)
-- 회사 DB 에는 이미 있는 테이블. 로컬 MMALL 스키마에 없어서 배치 쿼리에 쓰는 컬럼만 만든다.
-- 근거: 회사 hmfrnt PEAPrepPointDAO.selectPeCustPntInf (보유한도/충전가능포인트 조회 쿼리)
--   - 보유한도 = PE_CRD_MST.CERT_YN 이 'Y' 면 CM_OPER_BSIC_MST 'AP19'(2,000,000), 아니면 'AP09'(500,000)
--   - 잔액     = PE_CUST_PNT_INF.AVAL_PNT
--   - APLY_STRT_DT ~ APLY_END_DT : 그 금액을 적용하는 기간 (YYYYMMDD)
-- 실행: mmall 계정으로 1회
-- =====================================================================

CREATE TABLE PE_CUST_PNT_INF (
    MCUST_NO   VARCHAR2(10) NOT NULL,
    AVAL_PNT   NUMBER,                      -- 선불 보유 잔액 (보유한도 비교 대상)
    CONSTRAINT PK_PE_CUST_PNT_INF PRIMARY KEY (MCUST_NO)
);

CREATE TABLE PE_CRD_MST (
    MCUST_NO     VARCHAR2(10) NOT NULL,     -- 고객당 1행 (회사 확인)
    CERT_YN      VARCHAR2(1),               -- 'Y' = 한도상향(200만), NULL/'N' = 50만
    PREP_CRD_NO  VARCHAR2(20),
    USE_YN       VARCHAR2(1),
    CONSTRAINT PK_PE_CRD_MST PRIMARY KEY (MCUST_NO)
);

CREATE TABLE CM_OPER_BSIC_MST (
    OPER_BSIC_GBCD  VARCHAR2(10) NOT NULL,  -- AP09 = 기본 보유한도, AP19 = 상향 보유한도
    APLY_STRT_DT    VARCHAR2(8)  NOT NULL,
    APLY_END_DT     VARCHAR2(8)  NOT NULL,
    OPER_BSIC_VAL   VARCHAR2(100),          -- 금액이 문자열로 저장됨 ('500000', '2000000')
    USE_YN          VARCHAR2(1),
    CONSTRAINT PK_CM_OPER_BSIC_MST PRIMARY KEY (OPER_BSIC_GBCD, APLY_STRT_DT)
);

INSERT INTO CM_OPER_BSIC_MST VALUES ('AP09', '20260101', '99991231', '500000',  'Y');
INSERT INTO CM_OPER_BSIC_MST VALUES ('AP19', '20260101', '99991231', '2000000', 'Y');

-- 테스트 고객: TEST0001 은 한도 50만(CERT_YN='N'), 잔액 30만
INSERT INTO PE_CRD_MST      VALUES ('TEST0001', 'N', NULL, 'Y');
INSERT INTO PE_CUST_PNT_INF VALUES ('TEST0001', 300000);

COMMIT;

GRANT SELECT ON PE_CUST_PNT_INF  TO hmbatch;
GRANT SELECT ON PE_CRD_MST       TO hmbatch;
GRANT SELECT ON CM_OPER_BSIC_MST TO hmbatch;
