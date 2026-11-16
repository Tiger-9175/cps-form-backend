-- ============================================================
-- ChatBI 对话状态验收（只读）
-- ============================================================
SET DEFINE OFF;
SET HEADING OFF;
SET FEEDBACK OFF;
SET PAGESIZE 100;
SET LINESIZE 400;

PROMPT ==== 1. 状态总量 ====
SELECT 'STATE_CNT=' || COUNT(*) FROM LCQD.CHATBI_DIALOGUE_STATE;

PROMPT ==== 2. 意图分布 ====
SELECT 'INTENT=' || NVL(LAST_INTENT, '(NULL)') || '|CNT=' || COUNT(*)
  FROM LCQD.CHATBI_DIALOGUE_STATE
 GROUP BY LAST_INTENT
 ORDER BY COUNT(*) DESC;

PROMPT ==== 3. 最近状态 ====
SELECT 'STATE=' || CONVERSATION_ID
       || '|METRIC=' || NVL(ACTIVE_METRIC_CODE, '-')
       || '|TIME=' || NVL(TIME_RANGE, '-')
       || '|FILTERS=' || DBMS_LOB.SUBSTR(FILTERS_JSON, 300, 1)
       || '|GROUP=' || DBMS_LOB.SUBSTR(GROUP_BY_JSON, 200, 1)
       || '|INTENT=' || NVL(LAST_INTENT, '-')
  FROM (SELECT * FROM LCQD.CHATBI_DIALOGUE_STATE ORDER BY UPDATE_TIME DESC)
 WHERE ROWNUM <= 20;

EXIT;
