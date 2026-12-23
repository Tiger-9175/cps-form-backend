-- ============================================================
-- 智能体市场 - 应用模式（V5.6_010）
--
-- 背景：
--   同一个「智能体」在平台里有多种使用形态，原表无法区分：
--     1) EXTERNAL_BROWSER 打开系统浏览器（新窗口），配置访问地址
--     2) NEW_TAB          当前浏览器新页签，配置访问地址
--     3) PORTAL_TAB       门户内页卡，填写已有菜单路径，如 /caidan
--     4) EMBED_CHAT       平台内窗体对话，配置 Dify 密钥 + 服务地址
--
--     5) MARKET_TOOL      超市应用，另按需补齐 01 扩展目录中的两列
-- 设计：
--   · 只加一列 ACCESS_MODE，其它配置项复用已有 DIFY_APP_KEY / DIFY_BASE_URL / AGENT_URL；
--   · 由应用层按模式校验，门户页卡需提供有效的菜单路径；
--   · 历史数据回填：有密钥 → EMBED_CHAT；否则有地址 → NEW_TAB；否则留空（前端按旧逻辑兜底）。
--
-- 幂等：列已存在则跳过，可重复执行。
-- 回滚：ALTER TABLE DG_AGENT DROP COLUMN ACCESS_MODE;
-- ============================================================

SET SERVEROUTPUT ON

-- DG_AGENT 在 LCQD schema（若用其它账号执行，按实际 schema 调整）
ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
    v_cnt NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_cnt
      FROM USER_TAB_COLUMNS
     WHERE TABLE_NAME = 'DG_AGENT' AND COLUMN_NAME = 'ACCESS_MODE';

    IF v_cnt = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE DG_AGENT ADD (ACCESS_MODE VARCHAR2(30))';
        DBMS_OUTPUT.PUT_LINE('[V5.6_010] added column ACCESS_MODE');
    ELSE
        DBMS_OUTPUT.PUT_LINE('[V5.6_010] column ACCESS_MODE exists, skipped');
    END IF;

    -- 回填：无法判断模式的旧数据保持 NULL，前端按「有密钥=平台内对话」兜底
    EXECUTE IMMEDIATE '
        UPDATE DG_AGENT
           SET ACCESS_MODE = CASE
                 WHEN DIFY_APP_KEY IS NOT NULL AND LENGTH(TRIM(DIFY_APP_KEY)) > 0 THEN ''EMBED_CHAT''
                 WHEN AGENT_URL   IS NOT NULL AND LENGTH(TRIM(AGENT_URL))   > 0 THEN ''NEW_TAB''
                 ELSE NULL
               END
         WHERE ACCESS_MODE IS NULL';
    DBMS_OUTPUT.PUT_LINE('[V5.6_010] backfilled access mode: ' || SQL%ROWCOUNT || ' rows');

    COMMIT;
    DBMS_OUTPUT.PUT_LINE('[V5.6_010] done');
END;
/

COMMENT ON COLUMN DG_AGENT.ACCESS_MODE IS '应用模式：EXTERNAL_BROWSER 系统浏览器新窗口 / NEW_TAB 当前浏览器新页签 / PORTAL_TAB 门户内页卡 / EMBED_CHAT 平台内对话 / MARKET_TOOL 超市应用';
