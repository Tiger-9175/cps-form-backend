-- ============================================================
-- 智能体市场 - 调用日志维度补全（V5.6_008）
--
-- 背景（用量看板二期）：
--   一期只能回答「谁、哪个智能体、什么时候、成功没、多慢」；
--   二期要回答「哪个单位在用、哪次会话、首字多快」。缺的维度在这里补齐。
--
-- 新增列：
--   DEPT_ID / DEPT_NAME  单位（部门）快照 —— 埋点时解析写入，不在统计 SQL 里 join 平台库，
--                        这样人员调岗后历史统计口径不变，也不拖慢平台库。
--   UNIT_CODE            组织编码（平台口径，便于与其它系统对齐）
--   CONVERSATION_ID      关联 DG_AGENT_CONVERSATION.ID（可追溯到具体会话）
--   TTFT_MS              首字延迟（Time To First Token，衡量「体感快慢」，与总耗时不同）
--
-- 回填：历史数据按 CPS5ALL.SYS_USER.LAST_LOGIN_DEPT_ID → CPS5ALL.SYS_DEPT 补单位；
--       平台表不存在或无权限时跳过，不报错（只影响历史行的单位维度）。
--
-- 幂等：列/索引已存在则跳过；可重复执行。
-- 执行顺序：V5.6_001 → ... → 007 → 008（本脚本）
-- ============================================================

SET SERVEROUTPUT ON

DECLARE
    -- Oracle 要求：变量声明必须位于子程序声明之前（否则 PLS-00103）
    v_tab  NUMBER;
    v_plat NUMBER;

    PROCEDURE add_col_if_missing(p_col IN VARCHAR2, p_def IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt
          FROM USER_TAB_COLUMNS
         WHERE TABLE_NAME = 'DG_AGENT_INVOKE_LOG'
           AND COLUMN_NAME = p_col;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE 'ALTER TABLE DG_AGENT_INVOKE_LOG ADD ("' || p_col || '" ' || p_def || ')';
            DBMS_OUTPUT.PUT_LINE('[V5.6_008] added column ' || p_col);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_008] column ' || p_col || ' exists, skipped');
        END IF;
    END;

    PROCEDURE add_idx_if_missing(p_idx IN VARCHAR2, p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM USER_INDEXES
         WHERE TABLE_NAME = 'DG_AGENT_INVOKE_LOG' AND INDEX_NAME = p_idx;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_008] created index ' || p_idx);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_008] index ' || p_idx || ' exists, skipped');
        END IF;
    END;
BEGIN
    SELECT COUNT(*) INTO v_tab FROM USER_TABLES WHERE TABLE_NAME = 'DG_AGENT_INVOKE_LOG';
    IF v_tab = 0 THEN
        DBMS_OUTPUT.PUT_LINE('[V5.6_008] SKIP: DG_AGENT_INVOKE_LOG not found, run V5.6_006 first');
        RETURN;
    END IF;

    add_col_if_missing('DEPT_ID',         'VARCHAR2(50)');
    add_col_if_missing('DEPT_NAME',       'VARCHAR2(200)');
    add_col_if_missing('UNIT_CODE',       'VARCHAR2(100)');
    add_col_if_missing('CONVERSATION_ID', 'NUMBER(19)');
    add_col_if_missing('TTFT_MS',         'NUMBER(10)');

    -- 按单位看趋势 / 排行
    add_idx_if_missing('IDX_DG_AGENT_LOG_DEPT',
        'CREATE INDEX IDX_DG_AGENT_LOG_DEPT ON DG_AGENT_INVOKE_LOG (DEPT_ID, CREATE_TIME)');

    -- ---------------------------------------------------------
    -- 历史数据回填（仅单位维度；会话ID/首字延迟无法追溯，保持为空）
    -- 平台表在 CPS5ALL，无权限或不存在则跳过
    -- ---------------------------------------------------------
    SELECT COUNT(*) INTO v_plat FROM ALL_TABLES
     WHERE OWNER = 'CPS5ALL' AND TABLE_NAME IN ('SYS_USER', 'SYS_DEPT');
    IF v_plat = 2 THEN
        BEGIN
            -- 必须用动态 SQL：DEPT_ID 是本脚本刚 ALTER 出来的列，
            -- 静态 SQL 在 PL/SQL 编译期就会报 ORA-00904。
            EXECUTE IMMEDIATE '
                UPDATE DG_AGENT_INVOKE_LOG l
                   SET (DEPT_ID, DEPT_NAME) = (
                       SELECT d.ID, d.DEPT_NAME
                         FROM CPS5ALL.SYS_USER u
                         JOIN CPS5ALL.SYS_DEPT d ON d.ID = u.LAST_LOGIN_DEPT_ID
                        WHERE u.ID = l.USER_ID
                   )
                 WHERE l.DEPT_ID IS NULL
                   AND l.USER_ID IS NOT NULL
                   AND EXISTS (
                       SELECT 1
                         FROM CPS5ALL.SYS_USER u
                         JOIN CPS5ALL.SYS_DEPT d ON d.ID = u.LAST_LOGIN_DEPT_ID
                        WHERE u.ID = l.USER_ID
                   )';
            DBMS_OUTPUT.PUT_LINE('[V5.6_008] backfilled dept: ' || SQL%ROWCOUNT || ' rows');
        EXCEPTION
            WHEN OTHERS THEN
                DBMS_OUTPUT.PUT_LINE('[V5.6_008] backfill skipped: ' || SQLERRM);
        END;
    ELSE
        DBMS_OUTPUT.PUT_LINE('[V5.6_008] platform tables not found, backfill skipped');
    END IF;

    DBMS_OUTPUT.PUT_LINE('[V5.6_008] done');
END;
/

COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.DEPT_ID         IS '单位(部门)ID快照：埋点时按用户解析写入，避免统计时回查平台';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.DEPT_NAME       IS '单位(部门)名称快照';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.UNIT_CODE       IS '组织编码（平台口径）';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.CONVERSATION_ID IS '关联人机交互会话 ID（DG_AGENT_CONVERSATION.ID）';
COMMENT ON COLUMN DG_AGENT_INVOKE_LOG.TTFT_MS         IS '首字延迟(ms)：从发起到收到第一段回答';

COMMIT;
