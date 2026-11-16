-- ============================================================
-- 智能体市场（Agent Market）- 标签维护
-- 标签字典表：管理员在「我的智能体」中维护标签（分类），
-- 注册智能体时从标签中选择分类，市场端按标签筛选。
-- ============================================================

-- DG_AGENT_TAG：标签字典表
CREATE TABLE DG_AGENT_TAG (
    ID          NUMBER(19)    PRIMARY KEY,                  -- 主键
    TAG_NAME    VARCHAR2(100) NOT NULL,                     -- 标签/分类名称
    SORT        NUMBER(10)    DEFAULT 0,                    -- 排序值（升序展示）
    CREATE_TIME DATE          DEFAULT SYSDATE
);

-- 序列：主键自增
CREATE SEQUENCE SEQ_DG_AGENT_TAG START WITH 1 INCREMENT BY 1;

-- 初始标签（与现有分类对齐）
INSERT INTO DG_AGENT_TAG (ID, TAG_NAME, SORT) VALUES (SEQ_DG_AGENT_TAG.NEXTVAL, 'NL2SQL', 1);
INSERT INTO DG_AGENT_TAG (ID, TAG_NAME, SORT) VALUES (SEQ_DG_AGENT_TAG.NEXTVAL, '数据质量', 2);
INSERT INTO DG_AGENT_TAG (ID, TAG_NAME, SORT) VALUES (SEQ_DG_AGENT_TAG.NEXTVAL, '元数据', 3);
INSERT INTO DG_AGENT_TAG (ID, TAG_NAME, SORT) VALUES (SEQ_DG_AGENT_TAG.NEXTVAL, '数据安全', 4);
INSERT INTO DG_AGENT_TAG (ID, TAG_NAME, SORT) VALUES (SEQ_DG_AGENT_TAG.NEXTVAL, '数据建模', 5);
INSERT INTO DG_AGENT_TAG (ID, TAG_NAME, SORT) VALUES (SEQ_DG_AGENT_TAG.NEXTVAL, '治理诊断', 6);

COMMENT ON TABLE DG_AGENT_TAG IS '智能体市场-标签字典表（管理员维护，供注册分类与市场筛选）';
COMMENT ON COLUMN DG_AGENT_TAG.TAG_NAME IS '标签/分类名称';
COMMENT ON COLUMN DG_AGENT_TAG.SORT IS '排序值，升序展示';

COMMIT;
