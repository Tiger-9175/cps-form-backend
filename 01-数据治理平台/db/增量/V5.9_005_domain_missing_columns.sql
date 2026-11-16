-- ============================================================================
--  V5.9_005_domain_missing_columns.sql
--  补齐 DG_BUSINESS_DOMAIN 缺失的 8 个权责列
--
--  ★ 现象（2026-11-12 实测）：
--    「配置与字典 → 数据架构管理 → 新增根域」提示成功但树里没有新节点。
--    直接调 POST /api/form/business-domain 返回 HTTP 200 + {retCode:"500"}：
--      ORA-00904: "DATA_OWNER_LEADER": invalid identifier
--    与 DG_TABLE_BUSINESS_META 同一类问题：BusinessDomainDao.xml 引用了
--    BIZ_/IT_/DATA_ 权责列，但表里只有 14 列，不含这些。
--
--  缺列：BIZ_OWNER_DEPT / BIZ_OWNER_LEADER / BIZ_OWNER_USER
--        IT_OWNER_DEPT  / IT_OWNER_LEADER  / IT_OWNER_USER
--        DATA_OWNER_DEPT / DATA_OWNER_LEADER
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：加列前查 ALL_TAB_COLUMNS
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 100
SET LINESIZE 160

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  v_sql VARCHAR2(400);

  PROCEDURE add_col(p_col VARCHAR2, p_type VARCHAR2) IS
    n NUMBER;
  BEGIN
    SELECT COUNT(*) INTO n FROM ALL_TAB_COLUMNS
     WHERE OWNER = 'LCQD' AND TABLE_NAME = 'DG_BUSINESS_DOMAIN' AND COLUMN_NAME = p_col;
    IF n = 0 THEN
      v_sql := 'ALTER TABLE DG_BUSINESS_DOMAIN ADD (' || p_col || ' ' || p_type || ')';
      EXECUTE IMMEDIATE v_sql;
      DBMS_OUTPUT.PUT_LINE('  + ' || p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('  = ' || p_col || ' 已存在');
    END IF;
  END;
BEGIN
  DBMS_OUTPUT.PUT_LINE('===== 补齐 DG_BUSINESS_DOMAIN 权责列 =====');
  add_col('BIZ_OWNER_DEPT',    'VARCHAR2(200)');
  add_col('BIZ_OWNER_LEADER',  'VARCHAR2(100)');
  add_col('BIZ_OWNER_USER',    'VARCHAR2(100)');
  add_col('IT_OWNER_DEPT',     'VARCHAR2(200)');
  add_col('IT_OWNER_LEADER',   'VARCHAR2(100)');
  add_col('IT_OWNER_USER',     'VARCHAR2(100)');
  add_col('DATA_OWNER_DEPT',   'VARCHAR2(200)');
  add_col('DATA_OWNER_LEADER', 'VARCHAR2(100)');
  COMMIT;
  DBMS_OUTPUT.PUT_LINE('===== 完成 =====');
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：列数（期望 22）
PROMPT ============================================================
SELECT COUNT(*) AS COL_CNT FROM ALL_TAB_COLUMNS
 WHERE OWNER='LCQD' AND TABLE_NAME='DG_BUSINESS_DOMAIN';

EXIT
