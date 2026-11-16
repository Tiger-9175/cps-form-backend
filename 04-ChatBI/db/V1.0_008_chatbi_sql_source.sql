-- ============================================================
-- ChatBI SQL 模板来源：指标数据源字段 + 单位清单示例
-- ============================================================
SET DEFINE OFF;

BEGIN
    EXECUTE IMMEDIATE 'ALTER TABLE LCQD.CHATBI_SEM_METRIC ADD (DATASOURCE VARCHAR2(64))';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -01430 THEN RAISE; END IF;
END;
/

COMMENT ON COLUMN LCQD.CHATBI_SEM_METRIC.DATASOURCE IS 'SQL 模板使用的数据源：lcqd/dg/rs';

MERGE INTO LCQD.CHATBI_SEM_METRIC t
USING (
    SELECT 'UNIT_LIST' METRIC_CODE,
           '单位清单' METRIC_NAME,
           '单位清单,单位列表,单位名录,部门清单,组织清单,多少个单位,单位数量,单位数,公司有多少个单位' SYNONYMS,
           'SQL' SOURCE,
           q'[SELECT DEPT_NAME AS "单位名称",
       OWNER_NAME AS "负责人",
       CONTACT AS "联系方式"
  FROM LCQD.DG_QUALITY_OWNER_DEPT_MAP
 WHERE ENABLED = 1
 ORDER BY DEPT_NAME]' EXPR,
           'lcqd' DATASOURCE,
           '主数据' DOMAIN,
           '个' UNIT,
           '单位清单,单位列表,有哪些单位,公司现在有多少个单位,部门清单' SAMPLE_QUESTIONS,
           '单位名称:dimension,负责人:dimension,联系方式:dimension' RESULT_ROLES,
           '主数据管理组' DATA_OWNER,
           '从数仓部门映射表读取启用单位清单（SQL 模板示例）' DESCRIPTION
      FROM DUAL
) s
ON (t.METRIC_CODE = s.METRIC_CODE)
WHEN MATCHED THEN UPDATE SET
    t.METRIC_NAME = s.METRIC_NAME,
    t.SYNONYMS = s.SYNONYMS,
    t.SOURCE = s.SOURCE,
    t.EXPR = s.EXPR,
    t.DATASOURCE = s.DATASOURCE,
    t.DOMAIN = s.DOMAIN,
    t.UNIT = s.UNIT,
    t.SAMPLE_QUESTIONS = s.SAMPLE_QUESTIONS,
    t.RESULT_ROLES = s.RESULT_ROLES,
    t.DATA_OWNER = s.DATA_OWNER,
    t.DESCRIPTION = s.DESCRIPTION,
    t.UPDATE_TIME = SYSDATE
WHEN NOT MATCHED THEN INSERT (
    METRIC_NAME, METRIC_CODE, SYNONYMS, SOURCE, EXPR, DATASOURCE, DOMAIN, UNIT,
    SAMPLE_QUESTIONS, RESULT_ROLES, DATA_OWNER, DESCRIPTION, CREATE_TIME
) VALUES (
    s.METRIC_NAME, s.METRIC_CODE, s.SYNONYMS, s.SOURCE, s.EXPR, s.DATASOURCE, s.DOMAIN, s.UNIT,
    s.SAMPLE_QUESTIONS, s.RESULT_ROLES, s.DATA_OWNER, s.DESCRIPTION, SYSDATE
);

COMMIT;
