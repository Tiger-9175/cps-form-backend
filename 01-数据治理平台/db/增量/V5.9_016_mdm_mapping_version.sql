-- ============================================================================
--  V5.9_016_mdm_mapping_version.sql
--  字段映射版本化：让「映射变更 → 采集结果 → 开放接口」形成版本链
--
--  ★ 背景
--    用户反馈：在「数据接入-源视图配置」里新增映射字段后重新执行抽取，
--    采集结果的版次仍是 V1，与前一次采集的数据无法区分；
--    记录模块也没有版次筛选；开放接口只能拿到当前一份数据。
--
--  ★ 语义（与用户确认）
--    「版次」= 字段映射的变更次数，不是记录的修改次数。
--    字段映射范围一变 → 采集结果必然变 → 消费方拿到的数据也应能按版次区分。
--
--  ★ 与既有字段的关系（不要混用）
--    DG_MDM_RECORD.VERSION            记录被改过几次（原有，保持不变）
--    DG_MDM_RECORD_VERSION.VERSION_NO 快照序号（原有）
--    DG_MDM_RECORD.MAPPING_VERSION    ★ 新增：该数据由哪版字段映射产生
--
--  ★ 按历史版次查数据的原理
--    采集更新时先 snapshotVersion(旧值) 再覆盖主表：
--      更新前：主表 MAPPING_VERSION=1、快照无
--      升版后重采：先快照(旧值, MAPPING_VERSION=1) → 主表改为 MAPPING_VERSION=2
--      查 mappingVersion=1 → 主表查不到 → 回查快照拿到 V1 数据
--      查 mappingVersion=2 → 主表直接命中
--
--  幂等：所有 ADD COLUMN / CREATE 均先判断存在
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 120
SET LINESIZE 180

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  N NUMBER;
  PROCEDURE add_col(p_table VARCHAR2, p_col VARCHAR2, p_def VARCHAR2) IS
  BEGIN
    SELECT COUNT(*) INTO N FROM ALL_TAB_COLUMNS
     WHERE OWNER='LCQD' AND TABLE_NAME=p_table AND COLUMN_NAME=p_col;
    IF N = 0 THEN
      EXECUTE IMMEDIATE 'ALTER TABLE ' || p_table || ' ADD (' || p_col || ' ' || p_def || ')';
      DBMS_OUTPUT.PUT_LINE('  + ' || p_table || '.' || p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('  = ' || p_table || '.' || p_col || ' 已存在');
    END IF;
  END;
BEGIN
  -- ① 采集视图：当前字段映射版本号
  add_col('DG_MDM_SOURCE_VIEW', 'MAPPING_VERSION', 'NUMBER(10) DEFAULT 1');

  -- ② 记录：该数据由哪版映射产生
  add_col('DG_MDM_RECORD', 'MAPPING_VERSION', 'NUMBER(10) DEFAULT 1');

  -- ③ 快照：便于按历史版次回查
  add_col('DG_MDM_RECORD_VERSION', 'MAPPING_VERSION', 'NUMBER(10)');
END;
/

PROMPT
PROMPT ===== 映射版本历史表 =====
DECLARE
  N NUMBER;
BEGIN
  SELECT COUNT(*) INTO N FROM ALL_TABLES WHERE OWNER='LCQD' AND TABLE_NAME='DG_MDM_MAPPING_VERSION';
  IF N = 0 THEN
    EXECUTE IMMEDIATE '
      CREATE TABLE DG_MDM_MAPPING_VERSION (
        ID             NUMBER        PRIMARY KEY,
        SOURCE_VIEW_ID NUMBER        NOT NULL,
        DOMAIN_ID      NUMBER,
        VERSION_NO     NUMBER(10)    NOT NULL,
        MAPPINGS_JSON  CLOB,
        MAPPING_COUNT  NUMBER(10),
        CHANGE_DESC    VARCHAR2(500),
        CREATE_BY      VARCHAR2(50),
        CREATE_TIME    DATE
      )';
    DBMS_OUTPUT.PUT_LINE('  + DG_MDM_MAPPING_VERSION 已创建');
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = DG_MDM_MAPPING_VERSION 已存在');
  END IF;

  -- 唯一索引：同一视图下版次号唯一
  SELECT COUNT(*) INTO N FROM ALL_INDEXES
   WHERE OWNER='LCQD' AND INDEX_NAME='UK_DG_MDM_MAPVER';
  IF N = 0 THEN
    EXECUTE IMMEDIATE 'CREATE UNIQUE INDEX UK_DG_MDM_MAPVER ON DG_MDM_MAPPING_VERSION(SOURCE_VIEW_ID, VERSION_NO)';
    DBMS_OUTPUT.PUT_LINE('  + UK_DG_MDM_MAPVER 已创建');
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = UK_DG_MDM_MAPVER 已存在');
  END IF;

  -- 序列
  SELECT COUNT(*) INTO N FROM ALL_SEQUENCES
   WHERE SEQUENCE_OWNER='LCQD' AND SEQUENCE_NAME='SEQ_DG_MDM_MAPPING_VERSION';
  IF N = 0 THEN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_DG_MDM_MAPPING_VERSION START WITH 1 INCREMENT BY 1 NOCACHE';
    DBMS_OUTPUT.PUT_LINE('  + SEQ_DG_MDM_MAPPING_VERSION 已创建');
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = SEQ_DG_MDM_MAPPING_VERSION 已存在');
  END IF;

  COMMIT;
END;
/

PROMPT
PROMPT ===== 存量数据初始化 =====
-- 现有视图视为 V1（其映射从未被版本化）
UPDATE DG_MDM_SOURCE_VIEW SET MAPPING_VERSION = 1 WHERE MAPPING_VERSION IS NULL;
-- 现有记录视为 V1 采集
UPDATE DG_MDM_RECORD SET MAPPING_VERSION = 1 WHERE MAPPING_VERSION IS NULL;
COMMIT;

PROMPT
PROMPT ============================================================
PROMPT  自检
PROMPT ============================================================
COL TABLE_NAME FORMAT A28
COL COLUMN_NAME FORMAT A18
SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE
  FROM ALL_TAB_COLUMNS
 WHERE OWNER='LCQD'
   AND COLUMN_NAME = 'MAPPING_VERSION'
   AND TABLE_NAME LIKE 'DG\_MDM\_%' ESCAPE '\'
 ORDER BY TABLE_NAME;

PROMPT
SELECT COUNT(*) AS 视图数, SUM(NVL(MAPPING_VERSION,0)) AS 版本号合计
  FROM DG_MDM_SOURCE_VIEW;

EXIT
