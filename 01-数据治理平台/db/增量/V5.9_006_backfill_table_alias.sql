-- ============================================================================
--  V5.9_006_backfill_table_alias.sql
--  用数据库表注释回填「表中文名」，解决资产目录 616 条里只有 4 条有中文名的问题
--
--  ★ 背景（2026-11-13 资产目录体检）：
--    DG_TABLE_BUSINESS_META 有 616 条表元数据，但 TABLE_ALIAS（表中文名）只有 4~5 条有值，
--    导致资产目录列表基本显示英文物理表名，可读性极差。
--    而 Oracle 的 ALL_TAB_COMMENTS 里，549 张表本身就有中文注释（如
--    APP_CUSTOMED_DEFAULT → "默认配置表"），只是从未回填到元数据表。
--
--  ★ 覆盖情况（实测）：
--    616 张表分属 CPS5ALL(316) / CPS_MDS(300) / LCQD(2)
--    其中 549 张有表注释，已填别名仅 5 条 → 可回填约 544 条，覆盖率从 0.8% → 89%
--
--  ★ 原则：只填「空值」，绝不覆盖人工维护的 TABLE_ALIAS。
--    同名表在不同 schema 可能有多条注释，用 MAX() 取其一，避免 ORA-01427（单行子查询返回多行）。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：WHERE 限定别名空值，重复执行第二次影响 0 行
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 120
SET LINESIZE 170

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  n NUMBER;
BEGIN
  DBMS_OUTPUT.PUT_LINE('===== 回填前 =====');
  SELECT COUNT(*) INTO n FROM DG_TABLE_BUSINESS_META WHERE TABLE_ALIAS IS NOT NULL;
  DBMS_OUTPUT.PUT_LINE('  已填别名: ' || n || ' 条');

  UPDATE DG_TABLE_BUSINESS_META m
     SET m.TABLE_ALIAS = (
           SELECT MAX(c.COMMENTS)
             FROM ALL_TAB_COMMENTS c
            WHERE c.TABLE_NAME = m.TABLE_NAME
              AND c.TABLE_TYPE = 'TABLE'
              AND c.COMMENTS IS NOT NULL
              AND TRIM(c.COMMENTS) IS NOT NULL
         ),
         m.UPDATE_TIME = SYSDATE,
         m.UPDATE_BY   = 'BACKFILL_COMMENT'
   WHERE (m.TABLE_ALIAS IS NULL OR TRIM(m.TABLE_ALIAS) IS NULL)
     AND EXISTS (
           SELECT 1 FROM ALL_TAB_COMMENTS c
            WHERE c.TABLE_NAME = m.TABLE_NAME
              AND c.TABLE_TYPE = 'TABLE'
              AND c.COMMENTS IS NOT NULL
              AND TRIM(c.COMMENTS) IS NOT NULL
         );
  n := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('  本次回填: ' || n || ' 条');
  COMMIT;

  DBMS_OUTPUT.PUT_LINE('===== 回填后 =====');
  SELECT COUNT(*) INTO n FROM DG_TABLE_BUSINESS_META WHERE TABLE_ALIAS IS NOT NULL;
  DBMS_OUTPUT.PUT_LINE('  已填别名: ' || n || ' 条');
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：别名覆盖率
PROMPT ============================================================
SELECT COUNT(*) AS 总数,
       SUM(CASE WHEN TABLE_ALIAS IS NOT NULL THEN 1 ELSE 0 END) AS 有别名,
       ROUND(SUM(CASE WHEN TABLE_ALIAS IS NOT NULL THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 1) AS 覆盖率百分比
  FROM DG_TABLE_BUSINESS_META;

PROMPT
PROMPT  抽样（看中文名是否合理）
PROMPT ============================================================
SELECT * FROM (
  SELECT TABLE_NAME, SUBSTR(TABLE_ALIAS,1,30) AS 中文名, UPDATE_BY
    FROM DG_TABLE_BUSINESS_META
   WHERE UPDATE_BY = 'BACKFILL_COMMENT'
   ORDER BY TABLE_NAME
) WHERE ROWNUM <= 8;

PROMPT
PROMPT  回滚：
PROMPT    UPDATE DG_TABLE_BUSINESS_META SET TABLE_ALIAS = NULL
PROMPT     WHERE UPDATE_BY = 'BACKFILL_COMMENT';
PROMPT ============================================================

EXIT
