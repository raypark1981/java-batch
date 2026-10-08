# sbatch-api (hmbatch) 프로젝트 컨텍스트

## 개요
현대백화점 H.Point **사내 배치 시스템 `hmbatch` 를 학습용으로 재현**하는 골격 프로젝트.
회사 원본은 윈도우 PC에 있고, 이 프로젝트는 **캡처 → 재현 → 문서화** 사이클로 만들어짐.
`java-goods-legacy` 와 같은 성격 (실물 재현).

## 기술 스택
- Java 11, Maven, WAR 패키징 (Spring Boot 2.7.18 + `SpringBootServletInitializer`)
- Spring Batch 4.3 (`@EnableBatchProcessing`, `JobBuilderFactory`/`StepBuilderFactory`)
- Quartz (JDBC JobStore, Oracle) — 스케줄 트리거
- MyBatis 3.5, Oracle (`ojdbc8`)
- JWT(jjwt), Lombok

## 로컬 실행
- **JDK 11 필수** (Lombok 1.18.30 이 JDK 21+ 에서 깨짐)
- 실행: `HmbatchApplication` + **활성 프로파일 `local`**
- DB: 로컬 도커 오라클 `mmall-oracle` (`localhost:1521/XEPDB1`), 스키마 `hmbatch`/`hmbatch123`
- `application-local.yml` 에 datasource. `BATCH_*` / `QRTZ_*` 테이블 수동 생성 완료
- 커맨드라인: `JAVA_HOME=<jdk11> mvn clean package -DskipTests && java -jar target/hmbatch.war --spring.profiles.active=local`

## 진행 상황 문서 (필독)
- `docs/버전확인-진행상황.md` — 캡처로 확인된 구조 / TODO / 재현 파일 목록. **작업 전 항상 확인**
- `docs/스프링배치-사용가이드.md` — 사내 Confluence 사용자 가이드 정리
- `docs/예약충전-배치-수집쿼리.md` — java-goods-legacy 기반 예약충전 배치 수집 쿼리 (지정일/금액부족 분리)
- `docs/예약충전-규칙정리.md` — 예약충전 등록 규칙 → 배치 결제 조건 → 결제 순서 요약 (2026-10-07 기준, 사람용 한 장 요약)
- `docs/예약충전-배치-실행가이드.md` — 위 쿼리를 실제 Job 으로 만들어 등록→스케줄→자동실행까지
  **전체가 실제로 도는 과정을 로그/DB 증거와 함께 정리한 문서.** 처음 보는 사람은 이거 먼저 읽을 것.

## 패키지 구조 (실제 `package` 선언 기준)
```
com.hm.batch/
├── job/        Step 1: Job 등록/조회  (JobManagementController @RequestMapping("/job"))
│   ├── mapper/BatchJobInfoMapper + service/JobManagementService  ← 실제 구현 (BATCH_JOB_INFO 테이블)
├── param/      Step 2: 파라미터 등록  (BatchJobParamController)         ← job 하위 아님, 아직 스텁
├── schedule/   Step 3: 스케줄 등록 + 결재 워크플로                       ← job 하위 아님
│   ├── controller/ SchedulerController("/schedule"), BatchScheduleChangeReqController("/schedule/change")
│   ├── mapper/BatchScheduleMapper + service/SchedulerService  ← 실제 구현 (BATCH_SCHEDULE, ★ Quartz)
│   └── job/        BatchQuartzJob (★ Quartz → Spring Batch 연결부)
├── listener/   Step 4: 실행이력. BatchExecutionLogListener (실제 구현, BATCH_EXEC_HIS 테이블)
│               ★ 2026-09-30 캡처로 확정된 실제 위치 (job도 execution도 아니고 최상위 listener/)
├── ad.adb/     ★ 2026-09-30 캡처된 실제 배치 1건 통째로 (BatADBDelExpyVdoJob, 만료동영상삭제, 작성자 안민호).
│               개별 배치 표준 레이어 구조의 근거: config/controller/tasklet/service/mapper/dto 6계층.
│               재현은 아직 안 함 - "개별 배치는 이렇게 짠다"는 템플릿으로만 참고 중.
├── rsvcharge/  예약충전 배치 본체 (캡처 아님, 실제로 만든 배치 예시. 2026-09-30 위 ad.adb 구조로 재구성).
│               Job 2개: batRsvChrgSchdJob(지정일)/batRsvChrgBalJob(금액부족), 각각
│               config/{Job}Config + tasklet/{Job}Tasklet + service/{Job}Service +
│               controller/{Job}BatchController(POST .../run, 화면없이 Postman 호출용) 6계층.
│               dto/mapper 는 두 Job 공용. java-goods-legacy(MMALL 스키마) 조회.
├── config/     QuartzConnectionProvider, BatchInfraConfig
└── example/    학습용 임시 (캡처 근거 없음) — ExampleController, example/job/* (돌려볼 수 있는 예제 배치)
```

## 개별 배치 Job 표준 구조 (2026-09-30, `ad.adb` 캡처로 확정)

회사에서 배치 하나(예: 동영상 만료 삭제)를 만들 때 쓰는 표준 레이어 - **새 배치 만들 땐 이 구조를 따를 것**:
```
com.hm.batch.{업무2자}.{업무하위4자}/     예: ad.adb  (독립 배치 하나 = 독립 패키지)
├── config/{Job}Config.java     Job/Step 빈 정의만. 로직 없음.
├── tasklet/{Job}Tasklet.java   @Component implements Tasklet, 생성자주입. System.out 배너 + service 호출 한 줄.
├── service/{Job}Service.java   실제 처리 로직 (mapper 호출 포함) - Tasklet 은 여기 위임만 함.
├── mapper/{Job}Mapper.java     MyBatis @Mapper 인터페이스
├── dto/{X}Dto.java             @Data, 표준 Javadoc 헤더(@author/@since/@version/@Modification Information) 붙음
└── controller/{Job}BatchController.java
    - 화면 없이 Postman 등에서 URL 한 번 호출하는 용도
    - JobLauncher(빈이름 asyncJobLauncher) + Job 을 생성자로 직접 주입받음 (JobManagementService 안 거침)
    - POST .../run → JobParameters(timestamp, executeTime) 만 넣고 asyncJobLauncher.run() 호출
    - 응답은 JSON 아니고 평문 String ("...배치 작업이 시작되었습니다.")
```
이 Job 은 **Quartz 자동 스케줄(SchedulerService 경유)과 이 전용 컨트롤러(수동) 두 경로로 실행 가능** - 둘 다 결국 같은 `asyncJobLauncher.run(같은 Job빈, ...)`.

## 재현 원칙
- 회사 캡처 재현 영역(job/schedule/controller 등)은 **캡처에 보인 것만** 그대로. 안 보인 부분은 `// TODO 미확인` 주석 + 문서에 기록
- **"실제로 돌게 만들기" 요청 이후로는**, 스텁이던 서비스에 hmbatch 자체 테이블(BATCH_JOB_INFO/BATCH_SCHEDULE/BATCH_EXEC_HIS)을 만들어 실제 구현을 채움 — 캡처 근거는 없지만 동작은 확인됨. 코드 주석에 "2026-09-29/30, 동작 검증용" 식으로 구분 표시돼 있음.
- `rsvcharge/` 는 순수하게 "hmbatch 구조 위에서 실제 배치 하나를 끝까지 만들어보자"는 목적으로 만든 것 (회사 배치 아님, java-goods-legacy 데이터를 쓰는 예시 배치)
- 캡처 반영 시: ① 골격 코드 재현 ② `docs/버전확인-진행상황.md` 갱신 ③ 빌드+부팅 확인
- **MyBatis + Oracle: null 될 수 있는 String 파라미터는 항상 `jdbcType=VARCHAR` 명시.** 안 하면 "부적합한 열 유형: 1111" 이 null 일 때만 터져서 뒤늦게 발견됨 (실제로 여러 번 겪음, `docs/예약충전-배치-실행가이드.md` 9번 참고)

## 확인된 이슈/정정 (docs 참고)
- `application.yml`: 최상위 `quartz:` → `spring.quartz:` 로 정정해야 starter-quartz 가 읽음
- 오라클 `ORA-08177`: `spring.batch.jdbc.isolation-level-for-create: READ_COMMITTED` 로 대응
- `SchedulerService.deleteSchedule` 의 triggerKey(`name + "_trigger"`) 가 `registerSchedule`(`scheduleName`)과 불일치 — 버그 의심, 원본 재확인 필요
