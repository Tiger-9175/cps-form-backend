-- ============================================================================
--  V5.9_002_system_schedule_and_jobs.sql
--  补建 SYSTEM_SCHEDULE 表并登记 7 个定时任务（含新增的每日质量检查）
--
--  ★ 为什么需要这个脚本（2026-11-09 实测发现）：
--    SchedulerControlService 通过 SYSTEM_SCHEDULE 判断任务启停、回写执行时间，
--    SystemSettingsService 也从该表读任务清单；但库里**这张表根本不存在**。
--    因 isJobEnabled 在异常时默认返回 true，调度一直"看起来正常"，
--    而系统设置页的调度任务区始终是空的（代码注释里也写了“表可能不存在则返回空”）。
--
--  列名严格对齐代码：
--    SchedulerControlService : JOB_NAME / ENABLED / LAST_RUN_TIME
--    SystemSettingsService   : JOB_NAME / JOB_TITLE / DESCRIPTION / ENABLED /
--                              LAST_RUN_TIME / NEXT_RUN_TIME
--  额外保留 CRON_EXPRESSION 便于页面展示（代码未读取，不影响逻辑）。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--    docker cp V5.9_002_system_schedule_and_jobs.sql oracletrae:/tmp/v59b.sql
--    docker exec oracletrae bash -lc "sqlplus -s system/oracle@//localhost:1521/XEPDB1 @/tmp/v59b.sql"
--
--  幂等：建表前查 ALL_TABLES；登记用 MERGE（已存在则只更新标题/描述/cron，不覆盖 ENABLED）
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 120
SET LINESIZE 170

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

-- ===========================================================================
--  块 1：建表 + 序列
-- ===========================================================================
DECLARE
  n NUMBER;
BEGIN
  SELECT COUNT(*) INTO n FROM ALL_TABLES WHERE OWNER = 'LCQD' AND TABLE_NAME = 'SYSTEM_SCHEDULE';
  IF n = 0 THEN
    EXECUTE IMMEDIATE '
      CREATE TABLE SYSTEM_SCHEDULE (
        ID              NUMBER,
        JOB_NAME        VARCHAR2(100)  NOT NULL,
        JOB_TITLE       VARCHAR2(200),
        DESCRIPTION     VARCHAR2(500),
        CRON_EXPRESSION VARCHAR2(100),
        ENABLED         NUMBER(1)      DEFAULT 1 NOT NULL,
        LAST_RUN_TIME   DATE,
        NEXT_RUN_TIME   DATE,
        CREATE_TIME     DATE           DEFAULT SYSDATE,
        UPDATE_TIME     DATE           DEFAULT SYSDATE,
        CONSTRAINT PK_SYSTEM_SCHEDULE PRIMARY KEY (ID),
        CONSTRAINT UK_SYSTEM_SCHEDULE_JOB UNIQUE (JOB_NAME)
      )';
    DBMS_OUTPUT.PUT_LINE('  + 已创建表 SYSTEM_SCHEDULE');
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = 表 SYSTEM_SCHEDULE 已存在');
  END IF;

  SELECT COUNT(*) INTO n FROM ALL_SEQUENCES WHERE SEQUENCE_OWNER = 'LCQD' AND SEQUENCE_NAME = 'SEQ_SYSTEM_SCHEDULE';
  IF n = 0 THEN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_SYSTEM_SCHEDULE START WITH 1 INCREMENT BY 1 NOCACHE';
    DBMS_OUTPUT.PUT_LINE('  + 已创建序列 SEQ_SYSTEM_SCHEDULE');
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = 序列 SEQ_SYSTEM_SCHEDULE 已存在');
  END IF;

  COMMIT;
END;
/

-- ===========================================================================
--  块 2：登记 7 个定时任务（幂等：已存在则更新描述/cron，不动 ENABLED）
-- ===========================================================================
DECLARE
  TYPE t_job IS RECORD (
    job_name  VARCHAR2(100),
    title     VARCHAR2(200),
    descr     VARCHAR2(500),
    cron      VARCHAR2(100)
  );
  TYPE t_jobs IS TABLE OF t_job INDEX BY PLS_INTEGER;
  jobs t_jobs;
  v_cnt NUMBER;
BEGIN
  jobs(1).job_name := 'SCHEMA_MONITOR_DAILY';
  jobs(1).title    := '元数据采集与结构变更检查';
  jobs(1).descr    := '每日扫描数据库结构，识别新增/删除表与字段变更，并自动登记新表';
  jobs(1).cron     := '0 0 3 * * ?';

  jobs(2).job_name := 'QUALITY_CHECK_DAILY';
  jobs(2).title    := '每日质量检查';
  jobs(2).descr    := '按启用的检查规则扫描监控范围内的表，产出质量问题（P0-2 新增）';
  jobs(2).cron     := '0 30 2 * * ?';

  jobs(3).job_name := 'QUALITY_SAMPLING';
  jobs(3).title    := '质量抽样扫描';
  jobs(3).descr    := '按抽样规则抽取数据执行校验';
  jobs(3).cron     := '0 */5 * * * ?';

  jobs(4).job_name := 'ALERT_RULE_EVAL';
  jobs(4).title    := '预警规则评估';
  jobs(4).descr    := '每 30 分钟评估预警规则，触发预警事件';
  jobs(4).cron     := '0 */30 * * * ?';

  jobs(5).job_name := 'GOVERNANCE_SCORE_GLOBAL';
  jobs(5).title    := '全局治理评分';
  jobs(5).descr    := '计算全局治理评分并生成快照';
  jobs(5).cron     := '0 0 2 * * ?';

  jobs(6).job_name := 'GOVERNANCE_SCORE_DEPT';
  jobs(6).title    := '部门治理评分';
  jobs(6).descr    := '按部门维度计算治理评分';
  jobs(6).cron     := '0 10 2 * * ?';

  jobs(7).job_name := 'TABLE_GROWTH_SNAPSHOT';
  jobs(7).title    := '数据量快照';
  jobs(7).descr    := '采集表行数快照，用于数据量趋势与增长分析';
  jobs(7).cron     := '0 0 4 * * ?';

  FOR i IN 1 .. jobs.COUNT LOOP
    SELECT COUNT(*) INTO v_cnt FROM SYSTEM_SCHEDULE WHERE JOB_NAME = jobs(i).job_name;
    IF v_cnt = 0 THEN
      INSERT INTO SYSTEM_SCHEDULE (ID, JOB_NAME, JOB_TITLE, DESCRIPTION, CRON_EXPRESSION,
                                   ENABLED, CREATE_TIME, UPDATE_TIME)
      VALUES (SEQ_SYSTEM_SCHEDULE.NEXTVAL, jobs(i).job_name, jobs(i).title, jobs(i).descr,
              jobs(i).cron, 1, SYSDATE, SYSDATE);
      DBMS_OUTPUT.PUT_LINE('  + 登记 ' || jobs(i).job_name);
    ELSE
      -- 已存在：只同步标题/描述/cron，保留页面上设置过的启停状态
      UPDATE SYSTEM_SCHEDULE
         SET JOB_TITLE = jobs(i).title,
             DESCRIPTION = jobs(i).descr,
             CRON_EXPRESSION = jobs(i).cron,
             UPDATE_TIME = SYSDATE
       WHERE JOB_NAME = jobs(i).job_name;
      DBMS_OUTPUT.PUT_LINE('  = 已存在 ' || jobs(i).job_name || '（保留 ENABLED）');
    END IF;
  END LOOP;

  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：调度任务清单（期望 7 条，全部 ENABLED=1）
PROMPT ============================================================
SELECT JOB_NAME, JOB_TITLE, CRON_EXPRESSION, ENABLED,
       TO_CHAR(LAST_RUN_TIME, 'YYYY-MM-DD HH24:MI') AS LAST_RUN
  FROM SYSTEM_SCHEDULE
 ORDER BY JOB_NAME;

PROMPT
PROMPT  回滚：
PROMPT    DELETE FROM SYSTEM_SCHEDULE WHERE JOB_NAME = 'QUALITY_CHECK_DAILY';
PROMPT    -- 如需整表删除：DROP TABLE SYSTEM_SCHEDULE; DROP SEQUENCE SEQ_SYSTEM_SCHEDULE;
PROMPT ============================================================

EXIT
