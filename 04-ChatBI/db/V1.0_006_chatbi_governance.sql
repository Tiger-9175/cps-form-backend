-- ============================================================================
--  V1.0_006_chatbi_governance.sql
--  智能问数 · 指标版本/审批、LLM 用量、阈值告警
--
--    1. CHATBI_METRIC_VERSION  指标版本快照 + 审批状态
--    2. CHATBI_LLM_USAGE       每次大模型调用的 token/成本
--    3. CHATBI_ALERT_RULE      阈值告警规则
--    4. CHATBI_ALERT_EVENT     告警触发事件
--
--  幂等：表/序列/索引均先判存在；可重复执行。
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
-- 1. 指标版本/审批
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM all_tables
   WHERE owner = 'LCQD' AND table_name = 'CHATBI_METRIC_VERSION';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE CHATBI_METRIC_VERSION (
        ID              NUMBER(19) PRIMARY KEY,
        METRIC_NAME     VARCHAR2(100) NOT NULL,
        METRIC_CODE     VARCHAR2(64),
        VERSION_NO      NUMBER(10) NOT NULL,
        STATUS          VARCHAR2(16) NOT NULL,
        SNAPSHOT_JSON   CLOB NOT NULL,
        CHANGE_SUMMARY  VARCHAR2(500),
        APPLICANT_ID    VARCHAR2(64),
        APPLICANT_NAME  VARCHAR2(100),
        APPLY_TIME      DATE DEFAULT SYSDATE,
        APPROVER_ID     VARCHAR2(64),
        APPROVER_NAME   VARCHAR2(100),
        APPROVE_TIME    DATE,
        COMMENT_TEXT    VARCHAR2(1000)
      )]';
  END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_CHATBI_METRIC_VERSION START WITH 1 INCREMENT BY 1';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE UNIQUE INDEX UK_CHATBI_METRIC_VER ON CHATBI_METRIC_VERSION (METRIC_NAME, VERSION_NO)';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE INDEX IDX_CHATBI_METRIC_VER_ST ON CHATBI_METRIC_VERSION (STATUS, APPLY_TIME)';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 2. LLM 用量/成本
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM all_tables
   WHERE owner = 'LCQD' AND table_name = 'CHATBI_LLM_USAGE';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE CHATBI_LLM_USAGE (
        ID                NUMBER(19) PRIMARY KEY,
        USER_ID           VARCHAR2(64),
        CONVERSATION_ID   VARCHAR2(64),
        PURPOSE           VARCHAR2(32),
        MODEL             VARCHAR2(100),
        PROMPT_TOKENS     NUMBER(19),
        COMPLETION_TOKENS NUMBER(19),
        TOTAL_TOKENS      NUMBER(19),
        COST              NUMBER(19,6),
        LATENCY_MS        NUMBER(10),
        SUCCESS           CHAR(1),
        ERROR_MSG         VARCHAR2(500),
        CREATE_TIME       DATE DEFAULT SYSDATE
      )]';
  END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_CHATBI_LLM_USAGE START WITH 1 INCREMENT BY 1';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE INDEX IDX_CHATBI_LLM_USAGE_U ON CHATBI_LLM_USAGE (USER_ID, CREATE_TIME)';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 3. 阈值告警规则
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM all_tables
   WHERE owner = 'LCQD' AND table_name = 'CHATBI_ALERT_RULE';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE CHATBI_ALERT_RULE (
        ID                NUMBER(19) PRIMARY KEY,
        USER_ID           VARCHAR2(64) NOT NULL,
        METRIC_CODE       VARCHAR2(64),
        METRIC_NAME       VARCHAR2(100),
        COLUMN_NAME       VARCHAR2(100),
        OPERATOR          VARCHAR2(8),
        THRESHOLD         NUMBER(19,6),
        QUESTION          VARCHAR2(500),
        ENABLED           CHAR(1) DEFAULT '1',
        LAST_TRIGGER_TIME DATE,
        CREATE_TIME       DATE DEFAULT SYSDATE,
        UPDATE_TIME       DATE
      )]';
  END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_CHATBI_ALERT_RULE START WITH 1 INCREMENT BY 1';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE INDEX IDX_CHATBI_ALERT_RULE_U ON CHATBI_ALERT_RULE (USER_ID, ENABLED, METRIC_CODE)';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 4. 阈值告警事件
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM all_tables
   WHERE owner = 'LCQD' AND table_name = 'CHATBI_ALERT_EVENT';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE CHATBI_ALERT_EVENT (
        ID            NUMBER(19) PRIMARY KEY,
        RULE_ID       NUMBER(19),
        USER_ID       VARCHAR2(64),
        METRIC_NAME   VARCHAR2(100),
        COLUMN_NAME   VARCHAR2(100),
        OPERATOR      VARCHAR2(8),
        THRESHOLD     NUMBER(19,6),
        ACTUAL_VALUE  NUMBER(19,6),
        MESSAGE       VARCHAR2(500),
        CREATE_TIME   DATE DEFAULT SYSDATE
      )]';
  END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_CHATBI_ALERT_EVENT START WITH 1 INCREMENT BY 1';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE INDEX IDX_CHATBI_ALERT_EVENT_U ON CHATBI_ALERT_EVENT (USER_ID, CREATE_TIME)';
EXCEPTION WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 5. LLM 价格设置（每千 token，单位与币种由部署方约定；默认 0 表示不计价）
-- ----------------------------------------------------------------------------
INSERT INTO CHATBI_SETTING (SETTING_KEY, SETTING_VALUE, UPDATE_TIME)
SELECT 'llm.price-input-per-1k', '0', SYSDATE FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM CHATBI_SETTING WHERE SETTING_KEY = 'llm.price-input-per-1k');

INSERT INTO CHATBI_SETTING (SETTING_KEY, SETTING_VALUE, UPDATE_TIME)
SELECT 'llm.price-output-per-1k', '0', SYSDATE FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM CHATBI_SETTING WHERE SETTING_KEY = 'llm.price-output-per-1k');

COMMIT;

-- 自检
SELECT 'VER_TABLE=' || COUNT(*) FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_METRIC_VERSION';
SELECT 'USAGE_TABLE=' || COUNT(*) FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_LLM_USAGE';
SELECT 'RULE_TABLE=' || COUNT(*) FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_ALERT_RULE';
SELECT 'EVENT_TABLE=' || COUNT(*) FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_ALERT_EVENT';
EXIT
