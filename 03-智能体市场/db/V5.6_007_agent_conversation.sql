-- ============================================================
-- 智能体市场 - 人机交互会话与消息（Conversation / Message）V5.6_007
--
-- 背景：
--   此前「使用智能体」是把 DG_AGENT.AGENT_URL 直接塞进 iframe，页面与平台脱离：
--     · 平台拿不到用户问过什么、答案是什么 —— 无法做「个人交互历史」；
--     · 无法在平台内做流式渲染（回答在第三方页面里滚动）；
--     · 无法按用户 / 会话维度继续追问（多轮上下文丢失）。
--   本表为新的「人机交互界面」提供持久化底座：
--     DG_AGENT_CONVERSATION  一次会话（用户 × 智能体 × 标题 × Dify 会话ID）
--     DG_AGENT_MESSAGE       会话内消息（user / assistant，含状态与耗时）
--
-- 与 Dify 的关系：
--   DIFY_CONVERSATION_ID 保存 Dify 返回的会话 ID，用于多轮上下文续聊；
--   首轮为空，首答返回后回写。
--
-- 幂等：表 / 序列 / 索引已存在则跳过，可安全重复执行。
-- 回滚：DROP TABLE DG_AGENT_MESSAGE PURGE; DROP TABLE DG_AGENT_CONVERSATION PURGE;
-- ============================================================

SET SERVEROUTPUT ON

DECLARE
    PROCEDURE exec_if_table_missing(p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_TABLES WHERE TABLE_NAME = 'DG_AGENT_CONVERSATION';
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] created table DG_AGENT_CONVERSATION');
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] table DG_AGENT_CONVERSATION exists, skipped');
        END IF;
    END;

    PROCEDURE exec_if_msg_table_missing(p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_TABLES WHERE TABLE_NAME = 'DG_AGENT_MESSAGE';
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] created table DG_AGENT_MESSAGE');
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] table DG_AGENT_MESSAGE exists, skipped');
        END IF;
    END;

    PROCEDURE create_seq_if_missing(p_seq IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_SEQUENCES WHERE SEQUENCE_NAME = p_seq;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE 'CREATE SEQUENCE ' || p_seq || ' START WITH 1 INCREMENT BY 1';
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] created sequence ' || p_seq);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] sequence ' || p_seq || ' exists, skipped');
        END IF;
    END;

    PROCEDURE create_idx_if_missing(p_idx IN VARCHAR2, p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_INDEXES WHERE INDEX_NAME = p_idx;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] created index ' || p_idx);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_007] index ' || p_idx || ' exists, skipped');
        END IF;
    END;
BEGIN
    -- ---------------------------------------------------------
    -- 1) 会话表
    -- ---------------------------------------------------------
    exec_if_table_missing(
        'CREATE TABLE DG_AGENT_CONVERSATION (' ||
        'ID                   NUMBER(19)    PRIMARY KEY,' ||
        'AGENT_ID             NUMBER(19)    NOT NULL,' ||
        'AGENT_NAME           VARCHAR2(200),' ||
        'USER_ID              VARCHAR2(50)  NOT NULL,' ||
        'USER_NAME            VARCHAR2(100),' ||
        'TITLE                VARCHAR2(200),' ||
        'DIFY_CONVERSATION_ID VARCHAR2(100),' ||
        'MESSAGE_COUNT        NUMBER(10)    DEFAULT 0,' ||
        'LAST_TIME            DATE,' ||
        'DEL_FLAG             CHAR(1)       DEFAULT ''0'' NOT NULL,' ||
        'CREATE_BY            VARCHAR2(50),' ||
        'CREATE_TIME          DATE          DEFAULT SYSDATE,' ||
        'UPDATE_BY            VARCHAR2(50),' ||
        'UPDATE_TIME          DATE' ||
        ')');

    create_seq_if_missing('SEQ_DG_AGENT_CONVERSATION');

    -- 我的会话列表：按用户 + 未删除 + 最近活跃倒序
    create_idx_if_missing('IDX_DG_AGENT_CONV_USER',
        'CREATE INDEX IDX_DG_AGENT_CONV_USER ON DG_AGENT_CONVERSATION (USER_ID, DEL_FLAG, LAST_TIME)');
    -- 按智能体筛选会话
    create_idx_if_missing('IDX_DG_AGENT_CONV_AGENT',
        'CREATE INDEX IDX_DG_AGENT_CONV_AGENT ON DG_AGENT_CONVERSATION (USER_ID, AGENT_ID, DEL_FLAG)');

    -- ---------------------------------------------------------
    -- 2) 消息表
    -- ---------------------------------------------------------
    exec_if_msg_table_missing(
        'CREATE TABLE DG_AGENT_MESSAGE (' ||
        'ID              NUMBER(19)    PRIMARY KEY,' ||
        'CONVERSATION_ID NUMBER(19)    NOT NULL,' ||
        'AGENT_ID        NUMBER(19),' ||
        'USER_ID         VARCHAR2(50),' ||
        'ROLE            VARCHAR2(20)  NOT NULL,' ||
        'CONTENT         CLOB,' ||
        'STATUS          VARCHAR2(20),' ||
        'COST_MS         NUMBER(10),' ||
        'ERROR_MSG       VARCHAR2(1000),' ||
        'DEL_FLAG        CHAR(1)       DEFAULT ''0'' NOT NULL,' ||
        'CREATE_TIME     DATE          DEFAULT SYSDATE' ||
        ')');

    create_seq_if_missing('SEQ_DG_AGENT_MESSAGE');

    -- 会话内消息按时间正序取
    create_idx_if_missing('IDX_DG_AGENT_MSG_CONV',
        'CREATE INDEX IDX_DG_AGENT_MSG_CONV ON DG_AGENT_MESSAGE (CONVERSATION_ID, DEL_FLAG, CREATE_TIME)');

    DBMS_OUTPUT.PUT_LINE('[V5.6_007] done');
END;
/

COMMENT ON TABLE  DG_AGENT_CONVERSATION IS '智能体市场-人机交互会话（个人交互历史，按用户隔离）';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.AGENT_ID             IS '智能体ID（DG_AGENT.ID）';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.AGENT_NAME           IS '智能体名称（冗余，列表展示免回表）';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.USER_ID              IS '会话归属用户（请求头 X-User-Id，个人历史按此隔离）';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.TITLE                IS '会话标题（默认取首问前 40 字，可重命名）';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.DIFY_CONVERSATION_ID IS 'Dify 会话ID，用于多轮上下文续聊（首答后回写）';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.MESSAGE_COUNT        IS '消息条数（含提问与回答）';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.LAST_TIME            IS '最近一次对话时间';
COMMENT ON COLUMN DG_AGENT_CONVERSATION.DEL_FLAG             IS '软删除标记：0 正常 / 1 已删';

COMMENT ON TABLE  DG_AGENT_MESSAGE IS '智能体市场-人机交互消息（会话内提问与回答）';
COMMENT ON COLUMN DG_AGENT_MESSAGE.CONVERSATION_ID IS '所属会话（DG_AGENT_CONVERSATION.ID）';
COMMENT ON COLUMN DG_AGENT_MESSAGE.ROLE            IS '角色：USER 提问 / ASSISTANT 回答';
COMMENT ON COLUMN DG_AGENT_MESSAGE.CONTENT         IS '消息正文（回答为流式增量拼接后的完整文本）';
COMMENT ON COLUMN DG_AGENT_MESSAGE.STATUS          IS '状态：SUCCESS 成功 / FAIL 失败（失败时保留已生成的部分内容）';
COMMENT ON COLUMN DG_AGENT_MESSAGE.COST_MS         IS '回答耗时（毫秒）';
COMMENT ON COLUMN DG_AGENT_MESSAGE.ERROR_MSG       IS '失败原因（截断保存，排障用）';
COMMENT ON COLUMN DG_AGENT_MESSAGE.DEL_FLAG        IS '软删除标记：0 正常 / 1 已删';
