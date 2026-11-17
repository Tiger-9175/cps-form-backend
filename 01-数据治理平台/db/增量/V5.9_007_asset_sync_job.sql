-- ============================================================================
--  V5.9_007_asset_sync_job.sql
--  登记「每日资产同步」定时任务到 SYSTEM_SCHEDULE（P0.6）
--
--  背景：P0 打通了「表元数据 → 业务对象」同步接口，但是手动的。
--        新采集的表若不同步，资产目录会逐渐落后于元数据表。
--        本任务每日 04:30 兜底对齐一次（与质量检查 02:30、结构检查 03:00、
--        数据量快照 04:00 错开）。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：MERGE，已存在只更新标题/描述/cron，不覆盖页面上设置的启停状态
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 100
SET LINESIZE 160

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM SYSTEM_SCHEDULE WHERE JOB_NAME = 'ASSET_SYNC_DAILY';

  IF v_cnt = 0 THEN
    INSERT INTO SYSTEM_SCHEDULE (ID, JOB_NAME, JOB_TITLE, DESCRIPTION, CRON_EXPRESSION,
                                 ENABLED, CREATE_TIME, UPDATE_TIME)
    VALUES (SEQ_SYSTEM_SCHEDULE.NEXTVAL, 'ASSET_SYNC_DAILY',
            '每日资产同步',
            '把表元数据同步为资产对象，保证资产目录与元数据一致（P0.6）',
            '0 30 4 * * ?', 1, SYSDATE, SYSDATE);
    DBMS_OUTPUT.PUT_LINE('  + 已登记 ASSET_SYNC_DAILY');
  ELSE
    UPDATE SYSTEM_SCHEDULE
       SET JOB_TITLE = '每日资产同步',
           DESCRIPTION = '把表元数据同步为资产对象，保证资产目录与元数据一致（P0.6）',
           CRON_EXPRESSION = '0 30 4 * * ?',
           UPDATE_TIME = SYSDATE
     WHERE JOB_NAME = 'ASSET_SYNC_DAILY';
    DBMS_OUTPUT.PUT_LINE('  = ASSET_SYNC_DAILY 已存在，已同步描述（保留 ENABLED）');
  END IF;
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  当前调度任务清单（期望 8 条）
PROMPT ============================================================
SELECT JOB_NAME, JOB_TITLE, CRON_EXPRESSION, ENABLED,
       TO_CHAR(LAST_RUN_TIME,'YYYY-MM-DD HH24:MI') AS LAST_RUN
  FROM SYSTEM_SCHEDULE
 ORDER BY JOB_NAME;

EXIT
