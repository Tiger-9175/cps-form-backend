-- =====================================================================
-- 航枢平台 V5.1 数据标准子模块补全 DDL（字段映射 + 码值映射）
-- 变更内容：
--   DG_DATA_ELEMENT_MAPPING  数据元-物理字段映射
--   DG_REFERENCE_MAPPING     参考数据码值映射（源系统 -> 目标系统）
-- 执行日期：2026-08-19
-- 说明：补齐后，数据标准菜单「数据元管理-字段映射/合规检查」、
--       「参考数据管理-码值映射/统计分析」由纯前端 Mock 切换为真实后端。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 数据元字段映射表
-- ---------------------------------------------------------------------
CREATE TABLE DG_DATA_ELEMENT_MAPPING (
    ID                 NUMBER(19)      NOT NULL,
    ELEMENT_CODE       VARCHAR2(64)    NOT NULL,   -- 数据元标识符（关联 DG_DATA_ELEMENT.ELEMENT_CODE）
    ELEMENT_NAME       VARCHAR2(200),              -- 数据元名称（冗余展示）
    TABLE_NAME         VARCHAR2(128)   NOT NULL,   -- 物理表名
    TABLESPACE_NAME    VARCHAR2(64),               -- 表空间名
    COLUMN_NAME        VARCHAR2(128)   NOT NULL,   -- 物理字段名
    FIELD_TYPE         VARCHAR2(64),               -- 字段类型（如 VARCHAR2）
    FIELD_LENGTH       NUMBER(10),                 -- 字段长度
    COMPLIANCE_STATUS  VARCHAR2(32),               -- 合规状态：一致/不一致
    COMPLIANCE_DETAIL  VARCHAR2(500),              -- 差异说明
    STATUS             VARCHAR2(32)    DEFAULT '启用', -- 状态：启用/停用
    CREATE_TIME        DATE,
    UPDATE_TIME        DATE,
    CONSTRAINT PK_DATA_ELEMENT_MAPPING PRIMARY KEY (ID)
);

COMMENT ON TABLE  DG_DATA_ELEMENT_MAPPING IS '数据元字段映射';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.ELEMENT_CODE      IS '数据元标识符';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.ELEMENT_NAME      IS '数据元名称';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.TABLE_NAME        IS '物理表名';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.TABLESPACE_NAME   IS '表空间名';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.COLUMN_NAME       IS '物理字段名';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.FIELD_TYPE        IS '字段类型';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.FIELD_LENGTH      IS '字段长度';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.COMPLIANCE_STATUS IS '合规状态';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.COMPLIANCE_DETAIL IS '差异说明';
COMMENT ON COLUMN DG_DATA_ELEMENT_MAPPING.STATUS            IS '状态';

-- ---------------------------------------------------------------------
-- 2. 参考数据码值映射表
-- ---------------------------------------------------------------------
CREATE TABLE DG_REFERENCE_MAPPING (
    ID                 NUMBER(19)      NOT NULL,
    SOURCE_SYSTEM      VARCHAR2(64)    NOT NULL,   -- 源系统编码
    SOURCE_SYSTEM_NAME VARCHAR2(200),              -- 源系统名称
    SOURCE_CODE        VARCHAR2(64)    NOT NULL,   -- 源编码
    SOURCE_NAME        VARCHAR2(200),              -- 源名称
    TARGET_SYSTEM      VARCHAR2(64)    NOT NULL,   -- 目标系统编码
    TARGET_SYSTEM_NAME VARCHAR2(200),              -- 目标系统名称
    TARGET_CODE        VARCHAR2(64)    NOT NULL,   -- 目标编码
    TARGET_NAME        VARCHAR2(200),              -- 目标名称
    STATUS             VARCHAR2(32)    DEFAULT '已映射', -- 状态：已映射/待映射
    CREATE_TIME        DATE,
    UPDATE_TIME        DATE,
    CONSTRAINT PK_REFERENCE_MAPPING PRIMARY KEY (ID)
);

COMMENT ON TABLE  DG_REFERENCE_MAPPING IS '参考数据码值映射';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.SOURCE_SYSTEM      IS '源系统编码';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.SOURCE_SYSTEM_NAME IS '源系统名称';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.SOURCE_CODE        IS '源编码';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.SOURCE_NAME        IS '源名称';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.TARGET_SYSTEM      IS '目标系统编码';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.TARGET_SYSTEM_NAME IS '目标系统名称';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.TARGET_CODE        IS '目标编码';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.TARGET_NAME        IS '目标名称';
COMMENT ON COLUMN DG_REFERENCE_MAPPING.STATUS             IS '状态';

-- ---------------------------------------------------------------------
-- 3. 主键序列
-- ---------------------------------------------------------------------
CREATE SEQUENCE SEQ_DG_DATA_ELEMENT_MAPPING START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE SEQ_DG_REFERENCE_MAPPING   START WITH 1 INCREMENT BY 1 NOCACHE;

COMMIT;
