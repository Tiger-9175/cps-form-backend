-- ============================================================
-- 智能体市场 - 行为事件与日汇总（V5.6_009，用量看板三期）
--
-- 为什么需要：
--   调用日志只能回答「对话发生了什么」，回答不了「看了没看、点了没点、看完有没有真用」；
--   也无法支撑留存、漏斗、长期趋势（每天扫明细会越来越慢）。
--
-- 新增对象：
--   DG_AGENT_EVENT        行为事件：浏览详情 / 发起对话 / 成功回答 / 收藏 / 评价 / 打开地址
--   DG_AGENT_STAT_DAILY   日汇总：日期 × 智能体 × 单位 × 渠道，供长期趋势与预测
--
-- 口径：
--   事件是「用户动作」，日志是「调用结果」；漏斗 = 事件链（看详情 → 发起对话 → 成功回答），
--   成功率等质量指标仍以调用日志为准，两者不混用。
--
-- 幂等：表/序列/索引/汇总回填均可重复执行。
-- 执行顺序：V5.6_001 → ... → 008 → 009（本脚本）
-- ============================================================

SET SERVEROUTPUT ON

DECLARE
    PROCEDURE exec_if_table_missing(p_name IN VARCHAR2, p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_TABLES WHERE TABLE_NAME = p_name;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_009] created table ' || p_name);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_009] table ' || p_name || ' exists, skipped');
        END IF;
    END;

    PROCEDURE create_seq_if_missing(p_seq IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_SEQUENCES WHERE SEQUENCE_NAME = p_seq;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE 'CREATE SEQUENCE ' || p_seq || ' START WITH 1 INCREMENT BY 1';
            DBMS_OUTPUT.PUT_LINE('[V5.6_009] created sequence ' || p_seq);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_009] sequence ' || p_seq || ' exists, skipped');
        END IF;
    END;

    PROCEDURE create_idx_if_missing(p_idx IN VARCHAR2, p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_INDEXES WHERE INDEX_NAME = p_idx;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_009] created index ' || p_idx);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_009] index ' || p_idx || ' exists, skipped');
        END IF;
    END;
BEGIN
    -- ---------------------------------------------------------
    -- 1) 行为事件表
    -- ---------------------------------------------------------
    exec_if_table_missing('DG_AGENT_EVENT',
        'CREATE TABLE DG_AGENT_EVENT (' ||
        'ID              NUMBER(19)    PRIMARY KEY,' ||
        'AGENT_ID        NUMBER(19)    NOT NULL,' ||
        'AGENT_NAME      VARCHAR2(200),' ||
        'USER_ID         VARCHAR2(50),' ||
        'USER_NAME       VARCHAR2(100),' ||
        'DEPT_ID         VARCHAR2(50),' ||
        'DEPT_NAME       VARCHAR2(200),' ||
        'UNIT_CODE       VARCHAR2(100),' ||
        'EVENT_TYPE      VARCHAR2(30)  NOT NULL,' ||
        'CONVERSATION_ID NUMBER(19),' ||
        'REF_ID          NUMBER(19),' ||
        'EXT_JSON        VARCHAR2(1000),' ||
        'CREATE_TIME     DATE          DEFAULT SYSDATE' ||
        ')');

    create_seq_if_missing('SEQ_DG_AGENT_EVENT');

    create_idx_if_missing('IDX_DG_AGENT_EVT_TYPE',
        'CREATE INDEX IDX_DG_AGENT_EVT_TYPE ON DG_AGENT_EVENT (EVENT_TYPE, CREATE_TIME)');
    create_idx_if_missing('IDX_DG_AGENT_EVT_AGENT',
        'CREATE INDEX IDX_DG_AGENT_EVT_AGENT ON DG_AGENT_EVENT (AGENT_ID, CREATE_TIME)');
    create_idx_if_missing('IDX_DG_AGENT_EVT_USER',
        'CREATE INDEX IDX_DG_AGENT_EVT_USER ON DG_AGENT_EVENT (USER_ID, CREATE_TIME)');

    -- ---------------------------------------------------------
    -- 2) 日汇总表（唯一键保证 MERGE 幂等）
    -- ---------------------------------------------------------
    exec_if_table_missing('DG_AGENT_STAT_DAILY',
        'CREATE TABLE DG_AGENT_STAT_DAILY (' ||
        'STAT_DATE   DATE          NOT NULL,' ||
        'AGENT_ID    NUMBER(19)    NOT NULL,' ||
        'AGENT_NAME  VARCHAR2(200),' ||
        'DEPT_ID     VARCHAR2(50)  DEFAULT ''UNKNOWN'' NOT NULL,' ||
        'DEPT_NAME   VARCHAR2(200),' ||
        'CHANNEL     VARCHAR2(20)  DEFAULT ''ALL'' NOT NULL,' ||
        'TOTAL       NUMBER(19)    DEFAULT 0,' ||
        'SUCCESS     NUMBER(19)    DEFAULT 0,' ||
        'FAIL        NUMBER(19)    DEFAULT 0,' ||
        'COST_SUM    NUMBER(19)    DEFAULT 0,' ||
        'TTFT_SUM    NUMBER(19)    DEFAULT 0,' ||
        'TTFT_CNT    NUMBER(19)    DEFAULT 0,' ||
        'USER_CNT    NUMBER(19)    DEFAULT 0,' ||
        'CONV_CNT    NUMBER(19)    DEFAULT 0,' ||
        'UPDATE_TIME DATE          DEFAULT SYSDATE' ||
        ')');

    create_idx_if_missing('UK_DG_AGENT_STAT_DAILY',
        'CREATE UNIQUE INDEX UK_DG_AGENT_STAT_DAILY ON DG_AGENT_STAT_DAILY (STAT_DATE, AGENT_ID, DEPT_ID, CHANNEL)');

    DBMS_OUTPUT.PUT_LINE('[V5.6_009] done');
END;
/

COMMENT ON TABLE  DG_AGENT_EVENT IS '智能体市场-行为事件（浏览/发起对话/成功回答/收藏/评价/打开地址）';
COMMENT ON COLUMN DG_AGENT_EVENT.EVENT_TYPE IS 'DETAIL_VIEW 查看详情 / CHAT_START 发起对话 / CHAT_DONE 成功回答 / FAVORITE 收藏 / REVIEW 评价 / IFRAME_OPEN 打开地址';
COMMENT ON COLUMN DG_AGENT_EVENT.CONVERSATION_ID IS '关联会话ID（对话类事件）';
COMMENT ON COLUMN DG_AGENT_EVENT.REF_ID IS '关联业务ID（评价ID/收藏记录ID等）';
COMMENT ON COLUMN DG_AGENT_EVENT.EXT_JSON IS '扩展字段（JSON，如评分、渠道）';

COMMENT ON TABLE  DG_AGENT_STAT_DAILY IS '智能体市场-日汇总（日期×智能体×单位×渠道）';
COMMENT ON COLUMN DG_AGENT_STAT_DAILY.STAT_DATE IS '统计日期（TRUNC 到天）';
COMMENT ON COLUMN DG_AGENT_STAT_DAILY.CHANNEL   IS '渠道；未拆分时写 ALL';
COMMENT ON COLUMN DG_AGENT_STAT_DAILY.TTFT_SUM  IS '首字延迟合计（配合 TTFT_CNT 求均值）';

COMMIT;
