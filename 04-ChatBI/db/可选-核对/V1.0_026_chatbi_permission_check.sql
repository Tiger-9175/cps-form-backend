-- ============================================================
-- ChatBI P0-05 权限与治理验收（只读）
-- ============================================================
SET DEFINE OFF;
SET HEADING OFF;
SET FEEDBACK OFF;
SET PAGESIZE 100;
SET LINESIZE 400;

PROMPT ==== 1. 指标权限规则 ====
SELECT 'PERM=' || METRIC_CODE
       || '|TYPE=' || SUBJECT_TYPE
       || '|SUBJECT=' || SUBJECT_ID
       || '|EFFECT=' || EFFECT
       || '|STATUS=' || NVL(STATUS, '-')
  FROM LCQD.CHATBI_METRIC_PERMISSION
 ORDER BY METRIC_CODE, SUBJECT_TYPE, SUBJECT_ID;

PROMPT ==== 2. 权限规则数量 ====
SELECT 'PERM_CNT=' || COUNT(*) FROM LCQD.CHATBI_METRIC_PERMISSION WHERE STATUS = 'ACTIVE';

PROMPT ==== 3. 缺 owner 指标 ====
SELECT 'NO_OWNER=' || METRIC_NAME || '|CODE=' || NVL(METRIC_CODE, '-')
  FROM LCQD.CHATBI_SEM_METRIC
 WHERE DATA_OWNER IS NULL OR TRIM(DATA_OWNER) IS NULL;

PROMPT ==== 4. 最近拒绝审计（路由日志未命中/候选） ====
SELECT 'ROUTE=' || ID
       || '|USER=' || NVL(USER_ID, '-')
       || '|Q=' || QUESTION
       || '|SEL=' || NVL(SELECTED_METRIC, '-')
       || '|HIT=' || NVL(HIT_MODE, '-')
  FROM (SELECT * FROM LCQD.CHATBI_ROUTE_LOG ORDER BY ID DESC)
 WHERE ROWNUM <= 20;

EXIT;
