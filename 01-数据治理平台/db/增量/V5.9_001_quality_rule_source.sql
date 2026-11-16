-- ============================================================================
--  V5.9_001_quality_rule_source.sql
--  P0-2 标准驱动质量规则：为 DG_QUALITY_CHECK_RULE 增加「规则来源」标识
--
--  背景：
--    质量规则表原有 11 条规则，无法区分「手工配置」「从数据元派生」「数仓分层规则」，
--    导致同一来源的规则重复生成、也无法统计"有多少规则来自标准"。
--
--  改造：
--    SOURCE_TYPE   MANUAL / DERIVED / WAREHOUSE，默认 MANUAL（存量自动归类为手工）
--    SOURCE_REF_ID 来源对象ID：DERIVED 时为 DG_DATA_ELEMENT.ID
--    索引          (SOURCE_TYPE, SOURCE_REF_ID) 支持"该数据元已生成哪些规则"的幂等判断
--
--  ★ 结构：拆成「两个匿名块」
--      块 1：只做 ALTER TABLE ADD COLUMN + 索引（全动态 SQL）
--      块 2：DML 回填（此时列已存在，静态 SQL 可编译）
--    原因：PL/SQL 编译期校验列名，同块内先加列再用静态 SQL 会 ORA-00904
--          （V5.8 首次执行与本次首版均因此失败，务必保持拆块写法）
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--    docker cp V5.9_001_quality_rule_source.sql oracletrae:/tmp/v59.sql
--    docker exec oracletrae bash -lc "sqlplus -s system/oracle@//localhost:1521/XEPDB1 @/tmp/v59.sql"
--
--  幂等：加列前查 ALL_TAB_COLUMNS；索引捕获 -955
--  回滚：见文件末尾
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 120
SET LINESIZE 160

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

-- ===========================================================================
--  块 1：扩展表结构
-- ===========================================================================
DECLARE
  v_sql VARCHAR2(400);

  PROCEDURE add_col(p_col VARCHAR2, p_type VARCHAR2) IS
    n NUMBER;
  BEGIN
    SELECT COUNT(*) INTO n FROM ALL_TAB_COLUMNS
     WHERE OWNER = 'LCQD' AND TABLE_NAME = 'DG_QUALITY_CHECK_RULE' AND COLUMN_NAME = p_col;
    IF n = 0 THEN
      v_sql := 'ALTER TABLE DG_QUALITY_CHECK_RULE ADD (' || p_col || ' ' || p_type || ')';
      EXECUTE IMMEDIATE v_sql;
      DBMS_OUTPUT.PUT_LINE('  + 新增列 ' || p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('  = 列已存在 ' || p_col);
    END IF;
  END;
BEGIN
  DBMS_OUTPUT.PUT_LINE('===== 1) 扩展规则表：规则来源标识 =====');
  add_col('SOURCE_TYPE',   'VARCHAR2(32) DEFAULT ''MANUAL''');
  add_col('SOURCE_REF_ID', 'NUMBER');

  BEGIN
    EXECUTE IMMEDIATE 'CREATE INDEX IDX_DGQCR_SOURCE ON DG_QUALITY_CHECK_RULE (SOURCE_TYPE, SOURCE_REF_ID)';
    DBMS_OUTPUT.PUT_LINE('  + 索引 IDX_DGQCR_SOURCE');
  EXCEPTION WHEN OTHERS THEN
    IF SQLCODE = -955 THEN DBMS_OUTPUT.PUT_LINE('  = 索引已存在 IDX_DGQCR_SOURCE');
    ELSE RAISE; END IF;
  END;

  COMMIT;
END;
/

-- ===========================================================================
--  块 2：存量规则归类
-- ===========================================================================
DECLARE
  v_cnt NUMBER;
BEGIN
  UPDATE DG_QUALITY_CHECK_RULE SET SOURCE_TYPE = 'MANUAL' WHERE SOURCE_TYPE IS NULL;
  v_cnt := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('===== 2) 存量规则归类 MANUAL: ' || v_cnt || ' 行 =====');
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：规则来源分布（期望 MANUAL=11）
PROMPT ============================================================
SELECT NVL(SOURCE_TYPE,'(空)') AS SOURCE_TYPE, COUNT(*) AS CNT
  FROM DG_QUALITY_CHECK_RULE
 GROUP BY SOURCE_TYPE;

PROMPT
PROMPT  回滚：
PROMPT    ALTER TABLE DG_QUALITY_CHECK_RULE DROP COLUMN SOURCE_REF_ID;
PROMPT    ALTER TABLE DG_QUALITY_CHECK_RULE DROP COLUMN SOURCE_TYPE;
PROMPT    DROP INDEX IDX_DGQCR_SOURCE;
PROMPT ============================================================
