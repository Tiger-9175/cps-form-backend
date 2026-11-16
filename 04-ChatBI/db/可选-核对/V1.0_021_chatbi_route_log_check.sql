-- ============================================================
-- ChatBI 路由日志验收（只读）
-- ============================================================
SET DEFINE OFF;
SET HEADING OFF;
SET FEEDBACK OFF;
SET PAGESIZE 200;
SET LINESIZE 400;

PROMPT ==== 1. 日志总量 ====
SELECT 'ROUTE_LOG=' || COUNT(*) FROM LCQD.CHATBI_ROUTE_LOG;

PROMPT ==== 2. 路由分布 ====
SELECT 'HIT=' || NVL(HIT_MODE, '(NULL)') || '|CNT=' || COUNT(*)
  FROM LCQD.CHATBI_ROUTE_LOG
 GROUP BY HIT_MODE
 ORDER BY COUNT(*) DESC;

PROMPT ==== 3. 未命中 ====
SELECT 'NO_MATCH=' || COUNT(*)
  FROM LCQD.CHATBI_ROUTE_LOG
 WHERE HIT_MODE = 'NONE';

PROMPT ==== 4. 待澄清 ====
SELECT 'CLARIFY=' || COUNT(*)
  FROM LCQD.CHATBI_ROUTE_LOG
 WHERE NEED_CLARIFY = 'Y';

PROMPT ==== 5. 选中指标分布 ====
SELECT 'METRIC=' || NVL(SELECTED_METRIC, '(NONE)') || '|CNT=' || COUNT(*)
  FROM LCQD.CHATBI_ROUTE_LOG
 GROUP BY SELECTED_METRIC
 ORDER BY COUNT(*) DESC;

PROMPT ==== 6. 最近 20 条 ====
SELECT 'LOG=' || ID
       || '|Q=' || QUESTION
       || '|SEL=' || NVL(SELECTED_METRIC, '-')
       || '|CONF=' || NVL(TO_CHAR(CONFIDENCE), '-')
       || '|HIT=' || NVL(HIT_MODE, '-')
       || '|CLARIFY=' || NVL(NEED_CLARIFY, '-')
       || '|USER=' || NVL(USER_ID, '-')
  FROM (SELECT * FROM LCQD.CHATBI_ROUTE_LOG ORDER BY ID DESC)
 WHERE ROWNUM <= 20;

EXIT;
