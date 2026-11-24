-- ============================================================
-- 修复 MFG_ISSUE_TREND 契约字段：问题数 -> 完成率
-- 依据：指标描述和 API 返回值均为“现场问题及时完成率(%)”
-- ============================================================
SET DEFINE OFF;

UPDATE LCQD.CHATBI_METRIC_FIELD
   SET FIELD_NAME = '完成率',
       FIELD_TYPE = 'NUMBER',
       ROLE = 'MEASURE',
       UNIT = '%',
       ALIASES = '及时完成率,完成率'
 WHERE METRIC_CODE = 'MFG_ISSUE_TREND'
   AND FIELD_NAME = '问题数';

UPDATE LCQD.CHATBI_SOURCE_CONTRACT
   SET RESPONSE_SCHEMA = '[{"name":"月份","type":"STRING","role":"TIME","unit":null},{"name":"完成率","type":"NUMBER","role":"MEASURE","unit":"%"}]',
       UPDATE_TIME = SYSDATE
 WHERE SOURCE_REF = 'MFG_ISSUE_TREND';

COMMIT;

SELECT 'FIELD=' || FIELD_NAME || '|TYPE=' || FIELD_TYPE || '|ROLE=' || ROLE || '|UNIT=' || UNIT
  FROM LCQD.CHATBI_METRIC_FIELD
 WHERE METRIC_CODE = 'MFG_ISSUE_TREND';

EXIT;
