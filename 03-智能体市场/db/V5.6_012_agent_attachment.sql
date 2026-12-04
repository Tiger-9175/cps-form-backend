-- ============================================================
-- 智能体市场 - 平台内对话附件上传（V5.6_012）
--
-- 背景：
--   通过「平台内对话」（ACCESS_MODE = EMBED_CHAT，绑定 Dify 服务地址 + 应用密钥）
--   接入的智能体，其 Dify 应用可能是工作流（如「上传文档 → 解析 → 生成结论」）。
--   这类工作流必须由用户上传附件才能跑通，而市场当前没有上传入口。
--
-- 设计：
--   · 是否允许上传由人工按智能体配置（不同 Dify 应用能力不同，不能全局一刀切）；
--   · 默认 'N'（不允许），历史智能体行为保持不变，只有显式开启后才出现上传入口；
--   · 附件本身不落本地库：前端上传后由后端即时转发到 Dify /files/upload 取得
--     upload_file_id，仅把「文件名 + fileId + 类型」快照记在消息上，用于历史回放。
--
-- 幂等：列已存在则跳过，可重复执行。
-- 回滚：
--   ALTER TABLE DG_AGENT DROP COLUMN ALLOW_ATTACHMENT;
--   ALTER TABLE DG_AGENT_MESSAGE DROP COLUMN ATTACHMENTS;
-- ============================================================

SET SERVEROUTPUT ON

-- DG_AGENT / DG_AGENT_MESSAGE 在 LCQD schema（若用其它账号执行，按实际 schema 调整）
ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
    v_cnt NUMBER;
BEGIN
    -- 1) 智能体级开关：是否允许在平台内对话中上传附件
    SELECT COUNT(*) INTO v_cnt
      FROM USER_TAB_COLUMNS
     WHERE TABLE_NAME = 'DG_AGENT' AND COLUMN_NAME = 'ALLOW_ATTACHMENT';

    IF v_cnt = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE DG_AGENT ADD (ALLOW_ATTACHMENT CHAR(1) DEFAULT ''N'')';
        DBMS_OUTPUT.PUT_LINE('[V5.6_012] added column DG_AGENT.ALLOW_ATTACHMENT');
    ELSE
        DBMS_OUTPUT.PUT_LINE('[V5.6_012] DG_AGENT.ALLOW_ATTACHMENT exists, skipped');
    END IF;

    -- 历史数据统一落到 'N'：不改变现有智能体的可用形态
    EXECUTE IMMEDIATE '
        UPDATE DG_AGENT
           SET ALLOW_ATTACHMENT = ''N''
         WHERE ALLOW_ATTACHMENT IS NULL';
    DBMS_OUTPUT.PUT_LINE('[V5.6_012] normalized allow_attachment: ' || SQL%ROWCOUNT || ' rows');

    -- 2) 消息附件快照（仅当会话表已随 V5.6_007 建好时处理）
    SELECT COUNT(*) INTO v_cnt FROM USER_TABLES WHERE TABLE_NAME = 'DG_AGENT_MESSAGE';
    IF v_cnt > 0 THEN
        SELECT COUNT(*) INTO v_cnt
          FROM USER_TAB_COLUMNS
         WHERE TABLE_NAME = 'DG_AGENT_MESSAGE' AND COLUMN_NAME = 'ATTACHMENTS';
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE 'ALTER TABLE DG_AGENT_MESSAGE ADD (ATTACHMENTS VARCHAR2(2000))';
            DBMS_OUTPUT.PUT_LINE('[V5.6_012] added column DG_AGENT_MESSAGE.ATTACHMENTS');
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_012] DG_AGENT_MESSAGE.ATTACHMENTS exists, skipped');
        END IF;
    ELSE
        DBMS_OUTPUT.PUT_LINE('[V5.6_012] DG_AGENT_MESSAGE not found, skipped attachments column');
    END IF;

    COMMIT;
    DBMS_OUTPUT.PUT_LINE('[V5.6_012] done');
END;
/

COMMENT ON COLUMN DG_AGENT.ALLOW_ATTACHMENT IS '平台内对话是否允许上传附件：Y 允许 / N 不允许（默认 N，仅 EMBED_CHAT 模式生效）';

DECLARE
    v_cnt NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_cnt
      FROM USER_TAB_COLUMNS
     WHERE TABLE_NAME = 'DG_AGENT_MESSAGE' AND COLUMN_NAME = 'ATTACHMENTS';
    IF v_cnt > 0 THEN
        EXECUTE IMMEDIATE 'COMMENT ON COLUMN DG_AGENT_MESSAGE.ATTACHMENTS IS ''提问携带的附件快照（JSON 数组：fileName / uploadFileId / fileType）''';
    END IF;
END;
/
