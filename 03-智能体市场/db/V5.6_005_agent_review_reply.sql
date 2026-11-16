-- ============================================================
-- 智能体市场 - 评论回复能力补列（V5.6_005）
--
-- 背景（必读）：
--   V5.6_003 建 DG_AGENT_REVIEW 时只建了 7 列，但代码（AgentReview 实体 /
--   AgentReviewDao.xml）实际会写入并读取以下三列：
--       PARENT_ID           顶级评论 ID（回复必填，顶级评论为空）
--       REPLY_TO            被回复的评论 ID（对回复的回复）
--       REPLY_TO_USER_NAME  被回复人姓名（冗余展示，避免二次查询）
--   在全新环境仅执行 V5.6_001~004 建库后，任何「回复」操作都会报
--   ORA-00904: invalid identifier，回复功能不可用。
--
-- 本脚本幂等：列已存在则跳过，可安全重复执行。
-- 执行顺序：V5.6_001 → 002 → 003 → 004 → 005（本脚本）
-- ============================================================

SET SERVEROUTPUT ON

DECLARE
    v_tab NUMBER;   -- Oracle 要求：变量声明必须位于子程序声明之前

    -- 检查列是否存在，不存在则添加（保证重复执行不报错）
    PROCEDURE add_col_if_missing(p_col IN VARCHAR2, p_def IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt
          FROM USER_TAB_COLUMNS
         WHERE TABLE_NAME = 'DG_AGENT_REVIEW'
           AND COLUMN_NAME = p_col;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE 'ALTER TABLE DG_AGENT_REVIEW ADD ("' || p_col || '" ' || p_def || ')';
            DBMS_OUTPUT.PUT_LINE('[V5.6_005] added column ' || p_col);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_005] column ' || p_col || ' exists, skipped');
        END IF;
    END;

    -- 检查索引是否存在，不存在则创建
    PROCEDURE add_idx_if_missing(p_idx IN VARCHAR2, p_ddl IN VARCHAR2) IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt
          FROM USER_INDEXES
         WHERE TABLE_NAME = 'DG_AGENT_REVIEW'
           AND INDEX_NAME = p_idx;
        IF v_cnt = 0 THEN
            EXECUTE IMMEDIATE p_ddl;
            DBMS_OUTPUT.PUT_LINE('[V5.6_005] created index ' || p_idx);
        ELSE
            DBMS_OUTPUT.PUT_LINE('[V5.6_005] index ' || p_idx || ' exists, skipped');
        END IF;
    END;

BEGIN
    -- 前置检查：主表不存在则直接提示（说明执行顺序有误）
    SELECT COUNT(*) INTO v_tab FROM USER_TABLES WHERE TABLE_NAME = 'DG_AGENT_REVIEW';
    IF v_tab = 0 THEN
        DBMS_OUTPUT.PUT_LINE('[V5.6_005] SKIP: DG_AGENT_REVIEW not found, run V5.6_003 first');
        RETURN;
    END IF;

    add_col_if_missing('PARENT_ID',          'NUMBER(19)');
    add_col_if_missing('REPLY_TO',           'NUMBER(19)');
    add_col_if_missing('REPLY_TO_USER_NAME', 'VARCHAR2(100)');

    -- 回复列表按父评论查询（…WHERE PARENT_ID = ? ORDER BY CREATE_TIME）
    add_idx_if_missing('IDX_DG_AGENT_REVIEW_PARENT',
        'CREATE INDEX IDX_DG_AGENT_REVIEW_PARENT ON DG_AGENT_REVIEW (PARENT_ID, CREATE_TIME)');

    DBMS_OUTPUT.PUT_LINE('[V5.6_005] done');
END;
/

COMMENT ON COLUMN DG_AGENT_REVIEW.PARENT_ID IS '父评论ID（顶级评论为空；回复指向其所属顶级评论）';
COMMENT ON COLUMN DG_AGENT_REVIEW.REPLY_TO IS '被回复的评论ID（对回复的再回复）';
COMMENT ON COLUMN DG_AGENT_REVIEW.REPLY_TO_USER_NAME IS '被回复人姓名（冗余展示，避免二次查询）';
