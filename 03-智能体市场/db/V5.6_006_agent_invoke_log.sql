-- ============================================================
-- 智能体市场 - 调用日志（Invoke Log）V5.6_006
--
-- 背景：
--   此前只有 DG_AGENT.USE_COUNT 一个累计数字，无法回答「谁在用、什么时候用、
--   成功还是失败、慢不慢」。本表为「用量看板」提供原始度量数据。
--
-- 埋点位置（后端 AgentMarketService）：
--   CHANNEL = CHAT      流式对话  POST /{id}/chat
--   CHANNEL = BLOCKING  阻塞对话  POST /{id}/chat-blocking
--   CHANNEL = IFRAME    地址模式  POST /{id}/use（iframe 打开智能体）
--
-- 幂等：表/序列/索引已存在则跳过，可安全重复执行。
-- ============================================================

SET SERVEROUTPUT ON

DECLARE
    v_cnt NUMBER;

    PROCEDURE exec_if_table_missing(p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_TABLES WHERE TABLE_NAME = 'DG_AGENT_INVOKE_LOG';
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_006] created table DG_AGENT_INVOKE_LOG');
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_006] table DG_AGENT_INVOKE_LOG exists, skipped');
        END IF;
    END;

    PROCEDURE create_seq_if_missing(p_seq IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_SEQUENCES WHERE SEQUENCE_NAME = p_seq;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE 'CREATE SEQUENCE ' || p_seq || ' START WITH 1 INCREMENT BY 1';
            DBMS_OUTPUT.PUT_LINE('[V5.6_006] created sequence ' || p_seq);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_006] sequence ' || p_seq || ' exists, skipped');
        END IF;
    END;

    PROCEDURE create_idx_if_missing(p_idx IN VARCHAR2, p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_INDEXES WHERE INDEX_NAME = p_idx;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_006] created index ' || p_idx);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_006] index ' || p_idx || ' exists, skipped');
        END IF;
    END;
BEGIN
    exec_if_table_missing(
        'CREATE TABLE DG_AGENT_INVOKE_LOG (' ||
        'ID          NUMBER(19)    PRIMARY KEY,' ||
        'AGENT_ID    NUMBER(19)    NOT NULL,' ||
        'AGENT_NAME  VARCHAR2(200),' ||
        'USER_ID     VARCHAR2(50),' ||
        'USER_NAME   VARCHAR2(100),' ||
        'CHANNEL     VARCHAR2(20),' ||
        'STATUS      VARCHAR2(20),' ||
        'COST_MS     NUMBER(10),' ||
        'ERROR_MSG   VARCHAR2(1000),' ||
        'CREATE_TIME DATE          DEFAULT SYSDATE' ||
        ')');

    create_seq_if_missing('SEQ_DG_AGENT_INVOKE_LOG');

    -- 按智能体查趋势 / 明细
    create_idx_if_missing('IDX_DG_AGENT_LOG_AGENT',
        'CREATE INDEX IDX_DG_AGENT_LOG_AGENT ON DG_AGENT_INVOKE_LOG (AGENT_ID, CREATE_TIME)');
    -- 全平台按时间统计（看板趋势）
    create_idx_if_missing('IDX_DG_AGENT_LOG_TIME',
        'CREATE INDEX IDX_DG_AGENT_LOG_TIME ON DG_AGENT_INVOKE_LOG (CREATE_TIME)');
    -- 按用户统计（Top 用户）
    create_idx_if_missing('IDX_DG_AGENT_LOG_USER',
        'CREATE INDEX IDX_DG_AGENT_LOG_USER ON DG_AGENT_INVOKE_LOG (USER_ID, CREATE_TIME)');

    DBMS_OUTPUT.PUT_LINE('[V5.6_006] done');
END;
/

COMMENT ON TABLE  DG_AGENT_INVOKE_LOG IS '智能体市场-调用日志（用量看板数据源）';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.AGENT_ID   IS '智能体ID';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.AGENT_NAME IS '智能体名称（冗余，避免统计时回表）';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.USER_ID    IS '调用人ID（请求头 X-User-Id，可为空）';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.USER_NAME  IS '调用人姓名（请求头 X-User-Name，可为空）';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.CHANNEL    IS '调用渠道：CHAT 流式对话 / BLOCKING 阻塞对话 / IFRAME 地址模式';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.STATUS     IS '调用结果：SUCCESS 成功 / FAIL 失败';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.COST_MS    IS '耗时（毫秒）';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.ERROR_MSG  IS '失败原因（截断保存，排障用）';
