-- ============================================================
-- ChatBI 对话状态/QueryPlan 验收（只读）
-- ============================================================
SET DEFINE OFF;
SET HEADING OFF;
SET FEEDBACK OFF;
SET PAGESIZE 100;
SET LINESIZE 800;

PROMPT ==== 1. 状态与计划 ====
SELECT 'STATE=' || CONVERSATION_ID
       || '|METRIC=' || NVL(ACTIVE_METRIC_CODE, '-')
       || '|TIME=' || NVL(TIME_RANGE, '-')
       || '|FILTERS=' || DBMS_LOB.SUBSTR(FILTERS_JSON, 300, 1)
       || '|INTENT=' || NVL(LAST_INTENT, '-')
       || '|PLAN=' || DBMS_LOB.SUBSTR(LAST_PLAN_JSON, 500, 1)
  FROM (SELECT * FROM LCQD.CHATBI_DIALOGUE_STATE ORDER BY UPDATE_TIME DESC)
 WHERE ROWNUM <= 20;

PROMPT ==== 2. 有计划的会话数 ====
SELECT 'PLAN_CNT=' || COUNT(*)
  FROM LCQD.CHATBI_DIALOGUE_STATE
 WHERE LAST_PLAN_JSON IS NOT NULL;

EXIT;
