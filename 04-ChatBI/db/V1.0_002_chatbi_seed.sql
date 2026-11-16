-- ============================================================================
--  V1.0_002_chatbi_seed.sql
--  智能问数 · 种子数据（3 指标 + 1 API 目录 + 4 条欢迎页预设问法）
--
--  指标 ENDPOINT 指向本机模拟指标接口（chatbi.mock.enabled=true 时生效）：
--      http://127.0.0.1:11004/api/form/chatbi-mock/metric-api
--  内网接入真实指标平台时，只执行文件末尾的一条 UPDATE（REPLACE 前缀），代码零改动。
--
--  幂等：MERGE / NOT EXISTS，可重复执行，不覆盖管理员已改内容。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED

BEGIN
  EXECUTE IMMEDIATE 'ALTER SESSION SET CONTAINER = XEPDB1';
EXCEPTION
  WHEN OTHERS THEN NULL;
END;
/

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

-- ----------------------------------------------------------------------------
-- 1. 指标字典（生产制造域 3 指标）
-- ----------------------------------------------------------------------------
MERGE INTO CHATBI_SEM_METRIC t
USING (
  SELECT '各车间刚性/断线计划完成情况' AS METRIC_NAME, 'MFG_PLAN_COMPLETE' AS METRIC_CODE,
         '各车间刚性计划完成率,各车间断线计划执行率,各生产车间刚性断线计划达成情况,车间计划完成率' AS SYNONYMS,
         'API' AS SOURCE, NULL AS EXPR,
         'http://127.0.0.1:11004/api/form/chatbi-mock/metric-api?name=planComplete&month={month}' AS ENDPOINT,
         '生产制造' AS DOMAIN, '%' AS UNIT,
         '各车间刚性计划完成率,各车间断线计划完成率,刚性断线计划完成情况,车间计划完成率排名' AS SAMPLE_QUESTIONS,
         '反映各车间刚性生产计划与断线计划的执行完成进度(%)' AS DESCRIPTION
    FROM dual
  UNION ALL
  SELECT '现场问题及时完成率', 'MFG_ISSUE_DONE_RATE',
         '现场问题按时完成率,现场问题整改及时率,生产现场问题办结及时率,现场问题完成率',
         'API', NULL,
         'http://127.0.0.1:11004/api/form/chatbi-mock/metric-api?name=issueDoneRate&month={month}',
         '生产制造', '%',
         '现场问题及时完成率是多少,现场问题按时完成情况,现场问题整改及时率,现场问题办结率',
         '统计生产现场各类异常问题在规定期限内完成闭环处理的占比(%)'
    FROM dual
  UNION ALL
  SELECT '近6月现场问题趋势', 'MFG_ISSUE_TREND',
         '近6个月现场问题变化趋势,过去半年现场问题走势,现场问题完成率趋势',
         'API', NULL,
         'http://127.0.0.1:11004/api/form/chatbi-mock/metric-api?name=issueTrend&month={month}',
         '生产制造', '%',
         '近6月现场问题趋势,近6个月现场问题完成率走势,现场问题完成率月度趋势,过去半年现场问题完成率',
         '呈现最近6个月生产现场问题及时完成率的月度变化走向(%)'
    FROM dual
) s
ON (t.METRIC_CODE = s.METRIC_CODE)
WHEN NOT MATCHED THEN
  INSERT (METRIC_NAME, METRIC_CODE, SYNONYMS, SOURCE, EXPR, ENDPOINT, DOMAIN, UNIT,
          SAMPLE_QUESTIONS, DESCRIPTION, CREATE_BY, CREATE_TIME)
  VALUES (s.METRIC_NAME, s.METRIC_CODE, s.SYNONYMS, s.SOURCE, s.EXPR, s.ENDPOINT,
          s.DOMAIN, s.UNIT, s.SAMPLE_QUESTIONS, s.DESCRIPTION, 'system', SYSDATE);

-- ----------------------------------------------------------------------------
-- 2. 指标平台 API 目录
-- ----------------------------------------------------------------------------
MERGE INTO CHATBI_SEM_API t
USING (
  SELECT '生产管理-生产制造指标查询' AS API_NAME,
         '生产管理部指标平台登记的生产制造类指标查询(本机为模拟接口,返回样例数据)' AS DESCRIPTION,
         'http://127.0.0.1:11004/api/form/chatbi-mock/metric-api' AS ENDPOINT,
         'GET' AS METHOD,
         'name=指标编码(planComplete/issueDoneRate/issueTrend),month=月份(YYYY-MM,可选)' AS PARAMS_DESC,
         'planComplete=统一信封二维表; issueDoneRate=记录数组; issueTrend=单值对象{month,value}' AS RESULT_DESC
    FROM dual
) s
ON (t.API_NAME = s.API_NAME)
WHEN NOT MATCHED THEN
  INSERT (API_NAME, DESCRIPTION, ENDPOINT, METHOD, PARAMS_DESC, RESULT_DESC, CREATE_BY, CREATE_TIME)
  VALUES (s.API_NAME, s.DESCRIPTION, s.ENDPOINT, s.METHOD, s.PARAMS_DESC, s.RESULT_DESC, 'system', SYSDATE);

-- ----------------------------------------------------------------------------
-- 3. 预设问法（仅欢迎页 CHAT 4 条；SCHEMA 面板本期不迁）
-- ----------------------------------------------------------------------------
INSERT INTO CHATBI_SUGGESTION (ID, CONTENT, POSITION, SORT_NO, ENABLED, CREATE_BY, CREATE_TIME)
SELECT SEQ_CHATBI_SUGGESTION.NEXTVAL, s.CONTENT, 'CHAT', s.SORT_NO, 1, 'system', SYSDATE
  FROM (
        SELECT '各车间刚性计划完成率' AS CONTENT, 1 AS SORT_NO FROM dual UNION ALL
        SELECT '现场问题及时完成率是多少', 2 FROM dual UNION ALL
        SELECT '近6月现场问题趋势', 3 FROM dual UNION ALL
        SELECT '今年哪个月份的现场问题完成率最好', 4 FROM dual
       ) s
 WHERE NOT EXISTS (
        SELECT 1 FROM CHATBI_SUGGESTION t
         WHERE t.POSITION = 'CHAT' AND t.CONTENT = s.CONTENT
       );

-- ----------------------------------------------------------------------------
-- 4. 同义词补全（幂等追加，提升精确命中率）
-- ----------------------------------------------------------------------------
DECLARE
  PROCEDURE append_syn(p_code VARCHAR2, p_add VARCHAR2) IS
    l_syn VARCHAR2(500);
    w     VARCHAR2(50);
  BEGIN
    SELECT SYNONYMS INTO l_syn FROM CHATBI_SEM_METRIC WHERE METRIC_CODE = p_code;
    FOR i IN 1 .. REGEXP_COUNT(p_add, ',') + 1 LOOP
      w := TRIM(REGEXP_SUBSTR(p_add, '[^,]+', 1, i));
      IF INSTR(',' || l_syn || ',', ',' || w || ',') = 0 THEN
        IF l_syn IS NULL OR l_syn = '' THEN
          l_syn := w;
        ELSE
          l_syn := l_syn || ',' || w;
        END IF;
      END IF;
    END LOOP;
    UPDATE CHATBI_SEM_METRIC SET SYNONYMS = l_syn, UPDATE_TIME = SYSDATE, UPDATE_BY = 'system'
     WHERE METRIC_CODE = p_code;
  END;
BEGIN
  append_syn('MFG_PLAN_COMPLETE', '刚性计划完成率,断线计划完成率,各车间刚性计划完成情况,各车间断线计划完成情况');
  append_syn('MFG_ISSUE_TREND',   '现场问题');
END;
/

COMMIT;

-- ============================================================================
-- 内网切换真实指标平台：只改这一句（把前缀替换为真实地址后执行）
-- ============================================================================
-- UPDATE CHATBI_SEM_METRIC
--    SET ENDPOINT = REPLACE(ENDPOINT,
--          'http://127.0.0.1:11004/api/form/chatbi-mock/metric-api',
--          'http://<真实指标平台地址>/metric-api'),
--        UPDATE_BY = 'system', UPDATE_TIME = SYSDATE
--  WHERE METRIC_CODE LIKE 'MFG_%';
-- COMMIT;

-- ============================================================================
-- 自检
-- ============================================================================
PROMPT
PROMPT ============================================================
PROMPT  自检1：指标（期望 3 行）
PROMPT ============================================================
SELECT METRIC_CODE, METRIC_NAME, SOURCE, DOMAIN, UNIT, ENDPOINT
  FROM CHATBI_SEM_METRIC ORDER BY METRIC_CODE;

PROMPT
PROMPT ============================================================
PROMPT  自检2：API 目录（期望 1 行）
PROMPT ============================================================
SELECT API_NAME, METHOD, ENDPOINT FROM CHATBI_SEM_API;

PROMPT
PROMPT ============================================================
PROMPT  自检3：预设问法（期望 CHAT=4）
PROMPT ============================================================
SELECT POSITION, COUNT(*) AS CNT FROM CHATBI_SUGGESTION GROUP BY POSITION ORDER BY POSITION;
