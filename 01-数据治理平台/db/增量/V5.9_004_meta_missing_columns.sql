-- ============================================================================
--  V5.9_004_meta_missing_columns.sql
--  补齐 DG_TABLE_BUSINESS_META 缺失的 9 列（代码已引用、表中不存在）
--
--  ★ 为什么必须补（2026-11-12 实测）：
--    TableBusinessMetaMapper.xml 的 SELECT / INSERT / UPDATE 都引用了下列列，
--    但表里只有 31 列，不含这些 → 任何查询都抛
--      ORA-00904: "BIZ_OWNER_DEPT": invalid identifier
--    结果：「元数据工作台」的编辑标签抽屉打开时查不到记录（走 catch 空表单），
--          保存时又因同一原因失败；而异常响应格式与正常响应不同，
--          前端把它当成成功 → 出现「提示保存成功、实际没保存」。
--
--    缺列清单（与 Mapper 引用逐一对齐）：
--      ASSET_LEVEL         资产等级
--      BIZ_OWNER_DEPT      业务负责单位    BIZ_OWNER_LEADER   业务负责领导   BIZ_OWNER_USER   业务负责人
--      IT_OWNER_DEPT       IT负责单位      IT_OWNER_LEADER    IT负责领导     IT_OWNER_USER    IT负责人
--      DATA_OWNER_DEPT     数据负责单位    DATA_OWNER_LEADER  数据负责领导
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：加列前查 ALL_TAB_COLUMNS
--  回滚：文件末尾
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
     WHERE OWNER = 'LCQD' AND TABLE_NAME = 'DG_TABLE_BUSINESS_META' AND COLUMN_NAME = p_col;
    IF n = 0 THEN
      v_sql := 'ALTER TABLE DG_TABLE_BUSINESS_META ADD (' || p_col || ' ' || p_type || ')';
      EXECUTE IMMEDIATE v_sql;
      DBMS_OUTPUT.PUT_LINE('  + ' || p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('  = ' || p_col || ' 已存在');
    END IF;
  END;
BEGIN
  DBMS_OUTPUT.PUT_LINE('===== 补齐 DG_TABLE_BUSINESS_META 缺失列 =====');
  add_col('ASSET_LEVEL',       'VARCHAR2(50)');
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
PROMPT  自检：列数（期望 40）与缺失列（期望 0 行）
PROMPT ============================================================
SELECT COUNT(*) AS COL_CNT FROM ALL_TAB_COLUMNS
 WHERE OWNER='LCQD' AND TABLE_NAME='DG_TABLE_BUSINESS_META';

SELECT COLUMN_NAME FROM ALL_TAB_COLUMNS
 WHERE OWNER='LCQD' AND TABLE_NAME='DG_TABLE_BUSINESS_META'
   AND (COLUMN_NAME LIKE 'BIZ_%' OR COLUMN_NAME LIKE 'IT_OWNER%'
        OR COLUMN_NAME LIKE 'DATA_OWNER%' OR COLUMN_NAME = 'ASSET_LEVEL')
 ORDER BY COLUMN_NAME;

PROMPT
PROMPT  回滚：
PROMPT    ALTER TABLE DG_TABLE_BUSINESS_META DROP COLUMN ASSET_LEVEL;
PROMPT    ALTER TABLE DG_TABLE_BUSINESS_META DROP COLUMN BIZ_OWNER_DEPT;
PROMPT    ... 其余同理
PROMPT ============================================================

EXIT
