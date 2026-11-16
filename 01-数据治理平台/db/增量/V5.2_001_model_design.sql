-- =====================================================================
-- 航枢平台 V5.2 阶段2：数据建模平台
-- Phase 2: 模型设计器 + DDL 生成 + 版本管理 + 分层校验
-- 执行日期：2026-08-02
-- =====================================================================

-- ============================================================
-- DG_DM_MODEL: 模型主表
-- ============================================================
CREATE TABLE DG_DM_MODEL (
    ID                NUMBER PRIMARY KEY,
    MODEL_NAME        VARCHAR2(100) NOT NULL,         -- 模型名称（唯一）
    MODEL_DESC        VARCHAR2(500),                  -- 模型描述
    LAYER_CODE        VARCHAR2(10) NOT NULL,          -- 目标分层（ODS/DWD/DWS/DIM/ADS）
    BUSINESS_DOMAIN_ID NUMBER,                         -- 所属业务域ID
    SOURCE_TABLES     VARCHAR2(2000),                  -- 源表列表（JSON数组）
    STATUS            VARCHAR2(20) DEFAULT 'DRAFT',    -- 状态：DRAFT/PUBLISHED
    CREATED_BY        VARCHAR2(50),                    -- 创建人
    CREATE_TIME       DATE DEFAULT SYSDATE,
    UPDATE_TIME       DATE DEFAULT SYSDATE
);

COMMENT ON TABLE DG_DM_MODEL IS '数据模型设计主表';
COMMENT ON COLUMN DG_DM_MODEL.MODEL_NAME IS '模型名称（唯一）';
COMMENT ON COLUMN DG_DM_MODEL.LAYER_CODE IS '目标分层（ODS/DWD/DWS/DIM/ADS）';
COMMENT ON COLUMN DG_DM_MODEL.BUSINESS_DOMAIN_ID IS '所属业务域ID';
COMMENT ON COLUMN DG_DM_MODEL.SOURCE_TABLES IS '源表列表（JSON数组：[table1,table2]）';
COMMENT ON COLUMN DG_DM_MODEL.STATUS IS '状态：DRAFT(草稿)/PUBLISHED(已发布)';

CREATE SEQUENCE SEQ_DG_DM_MODEL START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE UNIQUE INDEX IDX_DM_MODEL_NAME ON DG_DM_MODEL(MODEL_NAME);
CREATE INDEX IDX_DM_MODEL_LAYER ON DG_DM_MODEL(LAYER_CODE);
CREATE INDEX IDX_DM_MODEL_STATUS ON DG_DM_MODEL(STATUS);

-- ============================================================
-- DG_DM_MODEL_TABLE: 模型内的表设计
-- ============================================================
CREATE TABLE DG_DM_MODEL_TABLE (
    ID                NUMBER PRIMARY KEY,
    MODEL_ID          NUMBER NOT NULL,                 -- 所属模型ID
    TABLE_NAME        VARCHAR2(100) NOT NULL,          -- 表名
    TABLE_ALIAS       VARCHAR2(200),                   -- 表中文名
    TABLE_DESC        VARCHAR2(500),                   -- 表描述
    PARTITION_COL     VARCHAR2(50) DEFAULT 'dt',       -- 分区字段
    SORT_ORDER        NUMBER DEFAULT 1,                -- 排序序号
    CONSTRAINT FK_MODEL_TABLE_MODEL FOREIGN KEY (MODEL_ID) REFERENCES DG_DM_MODEL(ID) ON DELETE CASCADE
);

COMMENT ON TABLE DG_DM_MODEL_TABLE IS '模型表设计';
COMMENT ON COLUMN DG_DM_MODEL_TABLE.TABLE_NAME IS '表名';
COMMENT ON COLUMN DG_DM_MODEL_TABLE.TABLE_ALIAS IS '表中文名';
COMMENT ON COLUMN DG_DM_MODEL_TABLE.PARTITION_COL IS '分区字段名';

CREATE SEQUENCE SEQ_DG_DM_MODEL_TABLE START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE INDEX IDX_DM_MT_MODEL ON DG_DM_MODEL_TABLE(MODEL_ID);

-- ============================================================
-- DG_DM_MODEL_FIELD: 模型内的字段设计
-- ============================================================
CREATE TABLE DG_DM_MODEL_FIELD (
    ID                NUMBER PRIMARY KEY,
    TABLE_ID          NUMBER NOT NULL,                 -- 所属表ID
    FIELD_NAME        VARCHAR2(100) NOT NULL,          -- 字段名
    FIELD_TYPE        VARCHAR2(20) NOT NULL,           -- 字段类型（VARCHAR2/NUMBER/DATE/CLOB等）
    FIELD_LENGTH      NUMBER,                          -- 字段长度
    FIELD_SCALE       NUMBER,                          -- 小数位
    IS_NULLABLE       NUMBER DEFAULT 1,                -- 是否可空（1是/0否）
    IS_PK             NUMBER DEFAULT 0,                -- 是否主键（1是/0否）
    DEFAULT_VALUE     VARCHAR2(200),                   -- 默认值
    FIELD_COMMENT     VARCHAR2(500),                   -- 字段注释
    SORT_ORDER        NUMBER DEFAULT 1,                -- 排序序号
    CONSTRAINT FK_MODEL_FIELD_TABLE FOREIGN KEY (TABLE_ID) REFERENCES DG_DM_MODEL_TABLE(ID) ON DELETE CASCADE
);

COMMENT ON TABLE DG_DM_MODEL_FIELD IS '模型字段设计';
COMMENT ON COLUMN DG_DM_MODEL_FIELD.FIELD_TYPE IS '字段类型（VARCHAR2/NUMBER/DATE/CLOB等）';
COMMENT ON COLUMN DG_DM_MODEL_FIELD.IS_NULLABLE IS '是否可空（1是/0否）';
COMMENT ON COLUMN DG_DM_MODEL_FIELD.IS_PK IS '是否主键（1是/0否）';
COMMENT ON COLUMN DG_DM_MODEL_FIELD.SORT_ORDER IS '排序序号';

CREATE SEQUENCE SEQ_DG_DM_MODEL_FIELD START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE INDEX IDX_DM_MF_TABLE ON DG_DM_MODEL_FIELD(TABLE_ID);

-- ============================================================
-- DG_DM_MODEL_VERSION: 模型版本快照
-- ============================================================
CREATE TABLE DG_DM_MODEL_VERSION (
    ID                NUMBER PRIMARY KEY,
    MODEL_ID          NUMBER NOT NULL,                 -- 所属模型ID
    VERSION_NO        NUMBER NOT NULL,                 -- 版本号（自增）
    DDL_SQL           CLOB,                            -- 生成的 DDL 语句
    SNAPSHOT_JSON     CLOB,                            -- 模型快照（JSON：含表/字段完整定义）
    CHANGE_DESC       VARCHAR2(1000),                  -- 变更说明
    CREATED_BY        VARCHAR2(50),                    -- 创建人
    CREATE_TIME       DATE DEFAULT SYSDATE,
    CONSTRAINT FK_MODEL_VERSION_MODEL FOREIGN KEY (MODEL_ID) REFERENCES DG_DM_MODEL(ID) ON DELETE CASCADE
);

COMMENT ON TABLE DG_DM_MODEL_VERSION IS '模型版本快照表';
COMMENT ON COLUMN DG_DM_MODEL_VERSION.VERSION_NO IS '版本号（每个模型自增）';
COMMENT ON COLUMN DG_DM_MODEL_VERSION.DDL_SQL IS '该版本生成的 DDL 语句';
COMMENT ON COLUMN DG_DM_MODEL_VERSION.SNAPSHOT_JSON IS '模型完整快照（JSON格式）';
COMMENT ON COLUMN DG_DM_MODEL_VERSION.CHANGE_DESC IS '变更说明';

CREATE SEQUENCE SEQ_DG_DM_MODEL_VERSION START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE INDEX IDX_DM_MV_MODEL ON DG_DM_MODEL_VERSION(MODEL_ID);
CREATE UNIQUE INDEX IDX_DM_MV_VER ON DG_DM_MODEL_VERSION(MODEL_ID, VERSION_NO);

COMMIT;
