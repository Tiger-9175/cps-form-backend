-- ============================================================================
--  V1.0_005_chatbi_conversation.sql
--  智能问数 · 服务端会话历史与回答反馈
--
--    1. CHATBI_CONVERSATION  会话（按 USER_ID 隔离）
--    2. CHATBI_MESSAGE       消息（用户问题 + 助手结果 JSON 快照）
--    3. CHATBI_FEEDBACK      回答反馈（有用/不对 + 备注）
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
-- 1. 会话表
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_CONVERSATION';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE CHATBI_CONVERSATION (
        ID          VARCHAR2(64) PRIMARY KEY,
        USER_ID     VARCHAR2(64) NOT NULL,
        USER_NAME   VARCHAR2(100),
        TITLE       VARCHAR2(200),
        LAST_TIME   DATE,
        CREATE_TIME DATE DEFAULT SYSDATE,
        UPDATE_TIME DATE,
        DEL_FLAG    CHAR(1) DEFAULT '0'
      )]';
  END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 2. 消息表（RESULT_JSON 保存完整 ChatBiAskResult，刷新后可还原卡片）
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_MESSAGE';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE CHATBI_MESSAGE (
        ID              NUMBER(19) PRIMARY KEY,
        CONVERSATION_ID VARCHAR2(64) NOT NULL,
        ROLE            VARCHAR2(16) NOT NULL,
        CONTENT         CLOB,
        RESULT_JSON     CLOB,
        STATUS          VARCHAR2(16),
        COST_MS         NUMBER(10),
        SORT_NO         NUMBER(10),
        CREATE_TIME     DATE DEFAULT SYSDATE
      )]';
  END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 3. 反馈表
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_FEEDBACK';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE CHATBI_FEEDBACK (
        ID              NUMBER(19) PRIMARY KEY,
        MESSAGE_ID      NUMBER(19) NOT NULL,
        CONVERSATION_ID VARCHAR2(64),
        USER_ID         VARCHAR2(64),
        RATING          VARCHAR2(8),
        COMMENT_TEXT    VARCHAR2(1000),
        CREATE_TIME     DATE DEFAULT SYSDATE
      )]';
  END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 4. 序列
-- ----------------------------------------------------------------------------
BEGIN
  EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_CHATBI_MESSAGE START WITH 1 INCREMENT BY 1';
EXCEPTION
  WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_CHATBI_FEEDBACK START WITH 1 INCREMENT BY 1';
EXCEPTION
  WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 5. 索引
-- ----------------------------------------------------------------------------
BEGIN
  EXECUTE IMMEDIATE 'CREATE INDEX IDX_CHATBI_CONV_USER ON CHATBI_CONVERSATION (USER_ID, DEL_FLAG, LAST_TIME)';
EXCEPTION
  WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE INDEX IDX_CHATBI_MSG_CONV ON CHATBI_MESSAGE (CONVERSATION_ID, ID)';
EXCEPTION
  WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'CREATE UNIQUE INDEX UK_CHATBI_FEEDBACK ON CHATBI_FEEDBACK (MESSAGE_ID, USER_ID)';
EXCEPTION
  WHEN OTHERS THEN IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

COMMENT ON TABLE CHATBI_CONVERSATION IS '智能问数会话（按用户隔离）';
COMMENT ON TABLE CHATBI_MESSAGE IS '智能问数消息（助手结果 JSON 快照）';
COMMENT ON TABLE CHATBI_FEEDBACK IS '智能问数回答反馈';

COMMIT;

-- 自检
SELECT 'CONV_TABLE=' || COUNT(*) FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_CONVERSATION';
SELECT 'MSG_TABLE=' || COUNT(*) FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_MESSAGE';
SELECT 'FB_TABLE=' || COUNT(*) FROM all_tables WHERE owner = 'LCQD' AND table_name = 'CHATBI_FEEDBACK';
EXIT
