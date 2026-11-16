-- ============================================================================
--  V1.3_001_result_sync_schedule.sql
--  数据同步「定时执行」与「全量对账」所需的配置列
--
--  执行身份：LCQD（与成果共享平台同库）
--  幂等：可重复执行
--
--  设计要点：
--    · SYNC_INTERVAL_MIN = 0 表示「仅手动执行」，默认 0 —— 不改变现有行为
--    · FULL_CHECK_INTERVAL_MIN = 0 表示「不做对账」，默认 0 —— 对账是危险操作，
--      只有源 SQL 返回**全量**数据时才可开启，否则会把源端过滤掉的记录误判为删除
-- ============================================================================
SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED

DECLARE
  -- 加列幂等：先查 USER_TAB_COLUMNS，避免依赖错误码
  PROCEDURE add_col(p_tab VARCHAR2, p_col VARCHAR2, p_type VARCHAR2) IS
    v NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v FROM USER_TAB_COLUMNS
     WHERE TABLE_NAME = UPPER(p_tab) AND COLUMN_NAME = UPPER(p_col);
    IF v = 0 THEN
      EXECUTE IMMEDIATE 'ALTER TABLE ' || p_tab || ' ADD (' || p_col || ' ' || p_type || ')';
      DBMS_OUTPUT.PUT_LINE('已加列: ' || p_tab || '.' || p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('已存在，跳过: ' || p_tab || '.' || p_col);
    END IF;
  END;
BEGIN
  -- 自动同步间隔（分钟）；0 = 仅手动
  add_col('RS_SYNC_CONFIG', 'SYNC_INTERVAL_MIN', 'NUMBER(6) DEFAULT 0');

  -- 全量对账间隔（分钟）；0 = 不对账
  add_col('RS_SYNC_CONFIG', 'FULL_CHECK_INTERVAL_MIN', 'NUMBER(6) DEFAULT 0');

  -- 上次全量对账时间
  add_col('RS_SYNC_CONFIG', 'LAST_FULL_CHECK_TIME', 'DATE');
END;
/

COMMENT ON COLUMN RS_SYNC_CONFIG.SYNC_INTERVAL_MIN      IS '自动同步间隔（分钟）；0=仅手动执行';
COMMENT ON COLUMN RS_SYNC_CONFIG.FULL_CHECK_INTERVAL_MIN IS '全量对账间隔（分钟）；0=不对账。仅当源 SQL 返回全量数据时启用';
COMMENT ON COLUMN RS_SYNC_CONFIG.LAST_FULL_CHECK_TIME  IS '上次全量对账时间';

-- 调度扫描用的索引（按状态 + 上次执行时间）
DECLARE
  PROCEDURE ddl_idx(p VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p;
  EXCEPTION WHEN OTHERS THEN
    IF SQLCODE IN (-955, -1408) THEN NULL; ELSE RAISE; END IF;
  END;
BEGIN
  ddl_idx(q'[CREATE INDEX IDX_RS_SYNC_CFG_SCHED ON RS_SYNC_CONFIG (STATUS, LAST_RUN_TIME)]');
  ddl_idx(q'[CREATE INDEX IDX_RS_SYNC_CFG_CHECK ON RS_SYNC_CONFIG (STATUS, LAST_FULL_CHECK_TIME)]');
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：新增 3 列（期望 3 行）
PROMPT ============================================================
SELECT COLUMN_NAME, DATA_TYPE, DATA_DEFAULT
  FROM USER_TAB_COLUMNS
 WHERE TABLE_NAME = 'RS_SYNC_CONFIG'
   AND COLUMN_NAME IN ('SYNC_INTERVAL_MIN','FULL_CHECK_INTERVAL_MIN','LAST_FULL_CHECK_TIME')
 ORDER BY COLUMN_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检：现有配置（默认 0 = 保持原有"仅手动"行为）
PROMPT ============================================================
SELECT CATEGORY_ID, STATUS, NVL(SYNC_INTERVAL_MIN,0) AS 自动同步分钟, NVL(FULL_CHECK_INTERVAL_MIN,0) AS 对账分钟
  FROM RS_SYNC_CONFIG;

EXIT
