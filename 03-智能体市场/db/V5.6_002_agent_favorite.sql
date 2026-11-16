-- ============================================================
-- 智能体市场 - 收藏关系表
-- 用户对智能体的收藏关系，用于「我的收藏」与市场卡片收藏状态。
-- ============================================================

-- DG_AGENT_FAVORITE：智能体收藏关系表
CREATE TABLE DG_AGENT_FAVORITE (
    ID          NUMBER(19)    PRIMARY KEY,                    -- 主键
    AGENT_ID    NUMBER(19)    NOT NULL,                       -- 智能体 ID（关联 DG_AGENT.ID）
    USER_ID     VARCHAR2(50)  NOT NULL,                       -- 收藏用户 ID（X-User-Id）
    CREATE_TIME DATE          DEFAULT SYSDATE                 -- 收藏时间
);

-- 序列：主键自增
CREATE SEQUENCE SEQ_DG_AGENT_FAVORITE START WITH 1 INCREMENT BY 1;

-- 唯一约束：同一用户对同一智能体仅可收藏一次（幂等基础）
CREATE UNIQUE INDEX UK_DG_AGENT_FAV ON DG_AGENT_FAVORITE (AGENT_ID, USER_ID);

COMMENT ON TABLE DG_AGENT_FAVORITE IS '智能体市场-收藏关系表';
COMMENT ON COLUMN DG_AGENT_FAVORITE.AGENT_ID IS '智能体 ID（关联 DG_AGENT.ID）';
COMMENT ON COLUMN DG_AGENT_FAVORITE.USER_ID IS '收藏用户 ID（请求头 X-User-Id）';
