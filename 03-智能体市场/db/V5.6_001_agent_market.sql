-- ============================================================
-- 智能体市场（Agent Market）
-- 采用「管理员提供地址」模式：注册智能体时由管理员提供智能体访问地址（AGENT_URL，
-- 如 Dify 分享链接 http://host/workflow/xxx），市场中使用智能体时直接打开该地址。
-- 旧版 DIFY_APP_KEY 字段保留，用于 API-Key 转发模式的兼容。
-- ============================================================

-- DG_AGENT：智能体主表
CREATE TABLE DG_AGENT (
    ID              NUMBER(19)    PRIMARY KEY,                    -- 主键
    AGENT_CODE      VARCHAR2(50)  NOT NULL,                       -- 唯一业务编码
    AGENT_NAME      VARCHAR2(200) NOT NULL,                       -- 智能体名称
    AVATAR_URL      VARCHAR2(500),                                -- 图标地址
    CATEGORY        VARCHAR2(50),                                 -- 分类：NL2SQL/数据质量/元数据/数据安全/数据建模/治理诊断
    DESCRIPTION     VARCHAR2(2000),                               -- 一句话/详细描述
    STATUS          VARCHAR2(20)  DEFAULT 'PUBLISHED',            -- DRAFT/PUBLISHED/OFFLINE
    VERSION         VARCHAR2(20)  DEFAULT 'v1.0',                 -- 版本号
    PUBLISHER_ID    VARCHAR2(50),                                 -- 发布人 ID
    PUBLISHER_NAME  VARCHAR2(100),                                -- 发布人姓名/团队
    MODEL_PROVIDER  VARCHAR2(50)  DEFAULT 'DIFY',                 -- 模型来源，默认 Dify
    DIFY_BASE_URL   VARCHAR2(500),                                -- Dify 服务地址（可空，为空用全局配置 dify.base-url）
    DIFY_APP_KEY    VARCHAR2(200),                                -- Dify 已发布应用的 API Key(app-xxx)，地址模式下可选
    AGENT_URL       VARCHAR2(1000),                               -- 智能体访问地址（管理员提供，如 Dify 分享链接）
    SYSTEM_PROMPT   CLOB,                                         -- 系统提示词（可选覆盖）
    CAPABILITIES    VARCHAR2(1000),                               -- 能力标签 JSON
    TOOLS           VARCHAR2(1000),                               -- 工具 JSON
    EXAMPLES        CLOB,                                         -- 使用示例 JSON
    RATING          NUMBER(3,1)   DEFAULT 0,                      -- 评分
    RATING_COUNT    NUMBER(19)    DEFAULT 0,                      -- 评分人数
    USE_COUNT       NUMBER(19)    DEFAULT 0,                      -- 使用次数
    FAVORITE_COUNT  NUMBER(19)    DEFAULT 0,                      -- 收藏数
    CREATE_BY       VARCHAR2(50),
    CREATE_TIME     DATE          DEFAULT SYSDATE,
    UPDATE_BY       VARCHAR2(50),
    UPDATE_TIME     DATE
);

-- 序列：主键自增
CREATE SEQUENCE SEQ_DG_AGENT START WITH 1 INCREMENT BY 1;

COMMENT ON TABLE DG_AGENT IS '智能体市场-智能体主表（管理员提供访问地址模式）';
COMMENT ON COLUMN DG_AGENT.DIFY_APP_KEY IS 'Dify 平台已发布应用的 API Key(app-xxx)，地址模式下可选';
COMMENT ON COLUMN DG_AGENT.DIFY_BASE_URL IS 'Dify 服务地址，为空时使用全局配置 dify.base-url';
COMMENT ON COLUMN DG_AGENT.AGENT_URL IS '智能体访问地址（管理员提供，如 Dify 分享链接 http://host/workflow/xxx）';
COMMENT ON COLUMN DG_AGENT.MODEL_PROVIDER IS '模型来源，默认 DIFY，预留扩展其他大模型平台';
