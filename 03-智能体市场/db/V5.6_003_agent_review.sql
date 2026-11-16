-- ============================================================
-- 智能体市场 - 评分与评论（Rating & Review）
-- 用户可对已注册智能体打分（1~5 星）并发表评论。
-- 提交后同步重算 DG_AGENT 的 RATING（平均分）与 RATING_COUNT（评分人数）。
-- ============================================================

-- DG_AGENT_REVIEW：智能体评分评论表
CREATE TABLE DG_AGENT_REVIEW (
    ID          NUMBER(19)    PRIMARY KEY,                    -- 主键
    AGENT_ID    NUMBER(19)    NOT NULL,                       -- 智能体 ID（关联 DG_AGENT.ID）
    USER_ID     VARCHAR2(50)  NOT NULL,                       -- 评价人 ID（请求头 X-User-Id）
    USER_NAME   VARCHAR2(100),                                -- 评价人姓名/昵称
    RATING      NUMBER(2)     NOT NULL,                       -- 评分 1~5
    CONTENT     VARCHAR2(2000),                               -- 评论内容（可空，允许只评分不评论）
    CREATE_TIME DATE          DEFAULT SYSDATE                 -- 评价时间
);

-- 序列：主键自增
CREATE SEQUENCE SEQ_DG_AGENT_REVIEW START WITH 1 INCREMENT BY 1;

-- 索引：按智能体 + 时间倒序查询评论列表
CREATE INDEX IDX_DG_AGENT_REVIEW_AGENT ON DG_AGENT_REVIEW (AGENT_ID, CREATE_TIME);

COMMENT ON TABLE DG_AGENT_REVIEW IS '智能体市场-评分评论表';
COMMENT ON COLUMN DG_AGENT_REVIEW.RATING IS '评分 1~5 星';
COMMENT ON COLUMN DG_AGENT_REVIEW.CONTENT IS '评论内容（可空，允许只评分不评论）';
