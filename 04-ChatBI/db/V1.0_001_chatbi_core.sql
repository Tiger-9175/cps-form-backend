-- ============================================================================
--  V1.0_001_chatbi_core.sql
--  智能问数（ChatBI）子平台 · 核心表结构
--
--  落位：LCQD schema（与 DG_/RS_ 同实例同 schema），前端/后端不新增数据源。
--  口径：主键 NUMBER(19) + 序列；时间 DATE DEFAULT SYSDATE；
--        审计列 CREATE_BY/CREATE_TIME/UPDATE_BY/UPDATE_TIME；软删 DEL_FLAG CHAR(1)。
--  幂等：全部 "不存在才建"（捕获 ORA-00955），可重复执行，不破坏已有数据。
--  范围：7 张表 + 4 个序列 + 索引 + 中文注释。
--        （SEM_RELATION / SEM_DRAFT / DATASOURCE / PROD_* 本期不建）
--  执行：以 LCQD 登录，或具备 LCQD 建表权限的账号执行。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 200
SET LINESIZE 200

-- 尽量切到 PDB；在 PDB 内以普通用户执行时会失败，忽略即可
BEGIN
  EXECUTE IMMEDIATE 'ALTER SESSION SET CONTAINER = XEPDB1';
EXCEPTION
  WHEN OTHERS THEN NULL;
END;
/

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  PROCEDURE ddl(p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
  EXCEPTION
    WHEN OTHERS THEN
      IF SQLCODE = -955 THEN
        NULL; -- ORA-00955: 对象名已被使用 → 已存在，跳过
      ELSE
        RAISE;
      END IF;
  END;
BEGIN
  -- ------------------------------------------------------------------
  -- 1. 指标字典
  -- ------------------------------------------------------------------
  ddl('CREATE TABLE CHATBI_SEM_METRIC (
        METRIC_NAME      VARCHAR2(100) NOT NULL,
        METRIC_CODE      VARCHAR2(64),
        SYNONYMS         VARCHAR2(500),
        SOURCE           VARCHAR2(10)  NOT NULL,
        EXPR             VARCHAR2(1000),
        ENDPOINT         VARCHAR2(500),
        DOMAIN           VARCHAR2(64),
        UNIT             VARCHAR2(32),
        SAMPLE_QUESTIONS VARCHAR2(1000),
        COLUMN_MAPPING   VARCHAR2(500),
        DIMENSIONS       VARCHAR2(500),
        TIME_FIELD       VARCHAR2(64),
        GRANULARITY      VARCHAR2(64),
        FILTERS          VARCHAR2(1000),
        PARAM_MAPPING    VARCHAR2(1000),
        RESULT_ROLES     VARCHAR2(500),
        DEFAULTS         VARCHAR2(1000),
        FRESHNESS        VARCHAR2(64),
        DATA_OWNER       VARCHAR2(64),
        DESCRIPTION      VARCHAR2(500),
        CREATE_BY        VARCHAR2(64),
        CREATE_TIME      DATE DEFAULT SYSDATE,
        UPDATE_BY        VARCHAR2(64),
        UPDATE_TIME      DATE,
        CONSTRAINT PK_CHATBI_SEM_METRIC PRIMARY KEY (METRIC_NAME),
        CONSTRAINT UK_CHATBI_SEM_METRIC_CODE UNIQUE (METRIC_CODE)
      )');

  -- ------------------------------------------------------------------
  -- 2. 指标平台 API 目录
  -- ------------------------------------------------------------------
  ddl('CREATE TABLE CHATBI_SEM_API (
        API_NAME     VARCHAR2(100) NOT NULL,
        DESCRIPTION  VARCHAR2(500),
        ENDPOINT     VARCHAR2(500),
        METHOD       VARCHAR2(10),
        PARAMS_DESC  VARCHAR2(500),
        RESULT_DESC  VARCHAR2(500),
        CREATE_BY    VARCHAR2(64),
        CREATE_TIME  DATE DEFAULT SYSDATE,
        UPDATE_BY    VARCHAR2(64),
        UPDATE_TIME  DATE,
        CONSTRAINT PK_CHATBI_SEM_API PRIMARY KEY (API_NAME)
      )');

  -- ------------------------------------------------------------------
  -- 3. 预设问法
  -- ------------------------------------------------------------------
  ddl('CREATE TABLE CHATBI_SUGGESTION (
        ID          NUMBER(19) NOT NULL,
        CONTENT     VARCHAR2(200) NOT NULL,
        POSITION    VARCHAR2(20) DEFAULT ''CHAT'' NOT NULL,
        SORT_NO     NUMBER DEFAULT 0,
        ENABLED     NUMBER(1) DEFAULT 1 NOT NULL,
        CREATE_BY   VARCHAR2(64),
        CREATE_TIME DATE DEFAULT SYSDATE,
        UPDATE_BY   VARCHAR2(64),
        UPDATE_TIME DATE,
        CONSTRAINT PK_CHATBI_SUGGESTION PRIMARY KEY (ID),
        CONSTRAINT UK_CHATBI_SUG UNIQUE (POSITION, CONTENT)
      )');

  -- ------------------------------------------------------------------
  -- 4. 用户看板（按用户隔离）
  -- ------------------------------------------------------------------
  ddl('CREATE TABLE CHATBI_BOARD (
        ID              NUMBER(19) NOT NULL,
        TITLE           VARCHAR2(200) NOT NULL,
        OWNER_USER_ID   VARCHAR2(64) NOT NULL,
        OWNER_USER_NAME VARCHAR2(100),
        DEL_FLAG        CHAR(1) DEFAULT ''0'' NOT NULL,
        CREATE_BY       VARCHAR2(64),
        CREATE_TIME     DATE DEFAULT SYSDATE NOT NULL,
        UPDATE_BY       VARCHAR2(64),
        UPDATE_TIME     DATE,
        CONSTRAINT PK_CHATBI_BOARD PRIMARY KEY (ID)
      )');

  ddl('CREATE INDEX IDX_CHATBI_BOARD_OWNER ON CHATBI_BOARD (OWNER_USER_ID, DEL_FLAG)');

  -- ------------------------------------------------------------------
  -- 5. 看板图表项
  -- ------------------------------------------------------------------
  ddl('CREATE TABLE CHATBI_BOARD_ITEM (
        ID           NUMBER(19) NOT NULL,
        BOARD_ID     NUMBER(19) NOT NULL,
        QUESTION     VARCHAR2(1000),
        SQL_TEXT     VARCHAR2(4000),
        CHART_TYPE   VARCHAR2(20),
        PAYLOAD_JSON CLOB,
        CREATE_BY    VARCHAR2(64),
        CREATE_TIME  DATE DEFAULT SYSDATE NOT NULL,
        UPDATE_BY    VARCHAR2(64),
        UPDATE_TIME  DATE,
        CONSTRAINT PK_CHATBI_BOARD_ITEM PRIMARY KEY (ID),
        CONSTRAINT FK_CHATBI_ITEM_BOARD FOREIGN KEY (BOARD_ID)
          REFERENCES CHATBI_BOARD (ID) ON DELETE CASCADE
      )');

  ddl('CREATE INDEX IDX_CHATBI_ITEM_BOARD ON CHATBI_BOARD_ITEM (BOARD_ID)');

  -- ------------------------------------------------------------------
  -- 6. 问答审计
  -- ------------------------------------------------------------------
  ddl('CREATE TABLE CHATBI_QUERY_LOG (
        ID              NUMBER(19) NOT NULL,
        SESSION_ID      VARCHAR2(64),
        QUESTION        VARCHAR2(1000),
        SQL_TEXT        VARCHAR2(4000),
        DURATION_MS     NUMBER,
        STATUS          VARCHAR2(10) NOT NULL,
        ERROR_MSG       VARCHAR2(2000),
        ENGINE_MODE     VARCHAR2(20),
        CHART_TYPE      VARCHAR2(20),
        ROW_COUNT       NUMBER,
        USER_ID         VARCHAR2(64),
        USER_NAME       VARCHAR2(100),
        DEPT_ID         VARCHAR2(64),
        CLIENT_IP       VARCHAR2(64),
        HIT_MODE        VARCHAR2(20),
        CANDIDATE_SCORE NUMBER(5,3),
        SESSION_TURN    NUMBER,
        CREATE_TIME     DATE DEFAULT SYSDATE NOT NULL,
        CONSTRAINT PK_CHATBI_QUERY_LOG PRIMARY KEY (ID)
      )');

  ddl('CREATE INDEX IDX_CHATBI_LOG_TIME   ON CHATBI_QUERY_LOG (CREATE_TIME)');
  ddl('CREATE INDEX IDX_CHATBI_LOG_STATUS ON CHATBI_QUERY_LOG (STATUS)');
  ddl('CREATE INDEX IDX_CHATBI_LOG_USER   ON CHATBI_QUERY_LOG (USER_ID, DEPT_ID)');

  -- ------------------------------------------------------------------
  -- 7. 运行时设置
  -- ------------------------------------------------------------------
  ddl('CREATE TABLE CHATBI_SETTING (
        SETTING_KEY   VARCHAR2(100) NOT NULL,
        SETTING_VALUE VARCHAR2(2000),
        UPDATE_BY     VARCHAR2(64),
        UPDATE_TIME   DATE DEFAULT SYSDATE NOT NULL,
        CONSTRAINT PK_CHATBI_SETTING PRIMARY KEY (SETTING_KEY)
      )');

  -- ------------------------------------------------------------------
  -- 序列
  -- ------------------------------------------------------------------
  ddl('CREATE SEQUENCE SEQ_CHATBI_BOARD      START WITH 1 INCREMENT BY 1 NOCACHE');
  ddl('CREATE SEQUENCE SEQ_CHATBI_BOARD_ITEM START WITH 1 INCREMENT BY 1 NOCACHE');
  ddl('CREATE SEQUENCE SEQ_CHATBI_QUERY_LOG  START WITH 1 INCREMENT BY 1 NOCACHE');
  ddl('CREATE SEQUENCE SEQ_CHATBI_SUGGESTION START WITH 1 INCREMENT BY 1 NOCACHE');

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[chatbi]: 7 张表 + 4 个序列写入完成');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[chatbi]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

-- ============================================================================
-- 中文注释（幂等，可重复执行）
-- ============================================================================
COMMENT ON TABLE  CHATBI_SEM_METRIC IS '智能问数-指标字典(业务术语→口径,生产由指标平台同步)';
COMMENT ON COLUMN CHATBI_SEM_METRIC.METRIC_NAME      IS '指标名称(逻辑主键)';
COMMENT ON COLUMN CHATBI_SEM_METRIC.METRIC_CODE      IS '指标平台侧稳定编码';
COMMENT ON COLUMN CHATBI_SEM_METRIC.SYNONYMS         IS '同义词,逗号分隔';
COMMENT ON COLUMN CHATBI_SEM_METRIC.SOURCE           IS '指标来源: SQL=数仓口径 / API=指标平台接口';
COMMENT ON COLUMN CHATBI_SEM_METRIC.EXPR             IS 'SQL 表达式口径';
COMMENT ON COLUMN CHATBI_SEM_METRIC.ENDPOINT         IS 'API 地址模板,{month} 为月份占位符';
COMMENT ON COLUMN CHATBI_SEM_METRIC.COLUMN_MAPPING   IS 'API 字段映射: 英文字段:中文列名,逗号分隔';
COMMENT ON COLUMN CHATBI_SEM_METRIC.DIMENSIONS       IS '可切分维度: 英文字段:中文名,逗号分隔';
COMMENT ON COLUMN CHATBI_SEM_METRIC.TIME_FIELD       IS '结果集时间列字段名';
COMMENT ON COLUMN CHATBI_SEM_METRIC.PARAM_MAPPING    IS '自然语言槽位→API 入参映射';
COMMENT ON COLUMN CHATBI_SEM_METRIC.RESULT_ROLES     IS '结果角色: 字段:time|dimension|measure';
COMMENT ON COLUMN CHATBI_SEM_METRIC.DEFAULTS         IS '缺省口径: timeRange=近6月';
COMMENT ON COLUMN CHATBI_SEM_METRIC.DATA_OWNER       IS '指标口径负责人';

COMMENT ON TABLE  CHATBI_SEM_API IS '智能问数-指标平台 API 目录';
COMMENT ON COLUMN CHATBI_SEM_API.PARAMS_DESC IS '入参说明';
COMMENT ON COLUMN CHATBI_SEM_API.RESULT_DESC IS '返回结构说明';

COMMENT ON TABLE  CHATBI_SUGGESTION IS '智能问数-预设问法(用户端预设词)';
COMMENT ON COLUMN CHATBI_SUGGESTION.CONTENT  IS '预设问法内容';
COMMENT ON COLUMN CHATBI_SUGGESTION.POSITION IS '展示位置: CHAT=欢迎页 / SCHEMA=数据集面板';
COMMENT ON COLUMN CHATBI_SUGGESTION.SORT_NO  IS '排序号,小者在前';
COMMENT ON COLUMN CHATBI_SUGGESTION.ENABLED  IS '是否启用: 1启用 / 0停用';

COMMENT ON TABLE  CHATBI_BOARD IS '智能问数-用户看板(按 OWNER_USER_ID 隔离)';
COMMENT ON COLUMN CHATBI_BOARD.TITLE           IS '看板名称';
COMMENT ON COLUMN CHATBI_BOARD.OWNER_USER_ID   IS '归属用户ID(平台登录用户)';
COMMENT ON COLUMN CHATBI_BOARD.OWNER_USER_NAME IS '归属用户姓名';
COMMENT ON COLUMN CHATBI_BOARD.DEL_FLAG        IS '删除标志: 0正常 / 1已删';

COMMENT ON TABLE  CHATBI_BOARD_ITEM IS '智能问数-看板图表项(收藏时的问答快照)';
COMMENT ON COLUMN CHATBI_BOARD_ITEM.QUESTION     IS '原始问题';
COMMENT ON COLUMN CHATBI_BOARD_ITEM.SQL_TEXT     IS '问答时的 SQL/接口标识(兼容字段)';
COMMENT ON COLUMN CHATBI_BOARD_ITEM.CHART_TYPE   IS '图表类型: bar/line/pie/number/table';
COMMENT ON COLUMN CHATBI_BOARD_ITEM.PAYLOAD_JSON IS '数据快照 JSON: {title,columns,rows,question}';

COMMENT ON TABLE  CHATBI_QUERY_LOG IS '智能问数-问答审计(成功/失败均记录)';
COMMENT ON COLUMN CHATBI_QUERY_LOG.USER_ID         IS '提问人(平台登录用户ID)';
COMMENT ON COLUMN CHATBI_QUERY_LOG.USER_NAME       IS '提问人姓名';
COMMENT ON COLUMN CHATBI_QUERY_LOG.DEPT_ID         IS '部门ID(平台身份上下文)';
COMMENT ON COLUMN CHATBI_QUERY_LOG.CLIENT_IP       IS '客户端IP(X-Forwarded-For 首位,降级 remoteAddr)';
COMMENT ON COLUMN CHATBI_QUERY_LOG.HIT_MODE        IS '语义命中方式: 精确命中/澄清/候选降级/未命中';
COMMENT ON COLUMN CHATBI_QUERY_LOG.CANDIDATE_SCORE IS '候选降级时最高相似度(0~1)';
COMMENT ON COLUMN CHATBI_QUERY_LOG.SESSION_TURN    IS '会话内第几轮提问';

COMMENT ON TABLE  CHATBI_SETTING IS '智能问数-运行时设置(热生效)';

-- ============================================================================
-- 自检
-- ============================================================================
PROMPT
PROMPT ============================================================
PROMPT  自检1：7 张表（期望 7 行）
PROMPT ============================================================
SELECT TABLE_NAME FROM USER_TABLES
 WHERE TABLE_NAME IN ('CHATBI_SEM_METRIC','CHATBI_SEM_API','CHATBI_SUGGESTION',
                      'CHATBI_BOARD','CHATBI_BOARD_ITEM','CHATBI_QUERY_LOG','CHATBI_SETTING')
 ORDER BY TABLE_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检2：4 个序列 + 5 个索引（期望 9 行）
PROMPT ============================================================
SELECT OBJECT_NAME, OBJECT_TYPE FROM USER_OBJECTS
 WHERE OBJECT_NAME IN ('SEQ_CHATBI_BOARD','SEQ_CHATBI_BOARD_ITEM','SEQ_CHATBI_QUERY_LOG',
                       'SEQ_CHATBI_SUGGESTION','IDX_CHATBI_BOARD_OWNER','IDX_CHATBI_ITEM_BOARD',
                       'IDX_CHATBI_LOG_TIME','IDX_CHATBI_LOG_STATUS','IDX_CHATBI_LOG_USER')
 ORDER BY OBJECT_TYPE, OBJECT_NAME;
