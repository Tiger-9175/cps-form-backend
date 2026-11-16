-- =====================================================================
-- 航枢平台 V5.1 数据标准三基座补全 DDL
-- 变更内容：新增「数据元管理」「参考数据管理」两张业务表与码值表
--   DG_DATA_ELEMENT    数据元
--   DG_REFERENCE_DICT  参考数据码表（值域）
--   DG_REFERENCE_VALUE 参考数据码值
-- 执行日期：2026-08-19
-- 说明：这三张表补齐后，数据标准菜单下的「数据元管理」「参考数据管理」
--       由纯前端 Mock 切换为真实后端 CRUD。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 数据元表（对齐前端 DATA_ELEMENT_SOURCE 字段）
-- ---------------------------------------------------------------------
CREATE TABLE DG_DATA_ELEMENT (
    ID              NUMBER(19)      NOT NULL,
    ELEMENT_CODE    VARCHAR2(64)    NOT NULL,   -- 标识符（如 DE001）
    CH_NAME         VARCHAR2(200)   NOT NULL,   -- 中文名称
    EN_NAME         VARCHAR2(200),              -- 英文名称
    DEFINITION      VARCHAR2(1000),             -- 定义说明
    DATA_TYPE       VARCHAR2(32),               -- 数据类型：字符串/数字/日期/布尔/枚举
    DATA_FORMAT     VARCHAR2(64),               -- 数据格式（如 VARCHAR(32)）
    VALUE_DOMAIN    VARCHAR2(64),               -- 值域编码（关联 DG_REFERENCE_DICT.CODE）
    UNIT            VARCHAR2(32),               -- 计量单位
    STANDARD_SOURCE VARCHAR2(256),              -- 来源标准（GB/T ...）
    SENSITIVE_LEVEL VARCHAR2(32),               -- 敏感等级：普通/敏感/重要
    TERM_CODE       VARCHAR2(64),               -- 关联术语编码（关联 DG_BUSINESS_TERM.TERM_CODE）
    TERM_NAME       VARCHAR2(200),              -- 关联术语名称（冗余）
    STATUS          VARCHAR2(32)    DEFAULT '启用', -- 状态：启用/停用
    CREATE_TIME     DATE,
    UPDATE_TIME     DATE,
    CONSTRAINT PK_DATA_ELEMENT PRIMARY KEY (ID)
);

COMMENT ON TABLE  DG_DATA_ELEMENT IS '数据元';
COMMENT ON COLUMN DG_DATA_ELEMENT.ELEMENT_CODE    IS '标识符';
COMMENT ON COLUMN DG_DATA_ELEMENT.CH_NAME         IS '中文名称';
COMMENT ON COLUMN DG_DATA_ELEMENT.EN_NAME         IS '英文名称';
COMMENT ON COLUMN DG_DATA_ELEMENT.DEFINITION      IS '定义说明';
COMMENT ON COLUMN DG_DATA_ELEMENT.DATA_TYPE       IS '数据类型';
COMMENT ON COLUMN DG_DATA_ELEMENT.DATA_FORMAT     IS '数据格式';
COMMENT ON COLUMN DG_DATA_ELEMENT.VALUE_DOMAIN    IS '值域编码（关联 DG_REFERENCE_DICT.CODE）';
COMMENT ON COLUMN DG_DATA_ELEMENT.UNIT            IS '计量单位';
COMMENT ON COLUMN DG_DATA_ELEMENT.STANDARD_SOURCE IS '来源标准';
COMMENT ON COLUMN DG_DATA_ELEMENT.SENSITIVE_LEVEL IS '敏感等级';
COMMENT ON COLUMN DG_DATA_ELEMENT.TERM_CODE       IS '关联术语编码';
COMMENT ON COLUMN DG_DATA_ELEMENT.TERM_NAME       IS '关联术语名称';
COMMENT ON COLUMN DG_DATA_ELEMENT.STATUS          IS '状态';

-- ---------------------------------------------------------------------
-- 2. 参考数据码表（对齐前端 REFERENCE_DICT_SOURCE 字段）
-- ---------------------------------------------------------------------
CREATE TABLE DG_REFERENCE_DICT (
    ID              NUMBER(19)      NOT NULL,
    CODE            VARCHAR2(64)    NOT NULL,   -- 码表编码（如 GENDER）
    NAME            VARCHAR2(200)   NOT NULL,   -- 码表名称
    SYSTEM_CODE     VARCHAR2(64),               -- 所属系统编码
    SYSTEM_NAME     VARCHAR2(200),              -- 所属系统名称
    DESCRIPTION     VARCHAR2(1000),             -- 描述
    STATUS          VARCHAR2(32)    DEFAULT '启用', -- 状态：启用/停用
    ENABLED         NUMBER(1)       DEFAULT 1,  -- 启用标志 1-启用 0-停用
    EFFECTIVE_DATE  VARCHAR2(32),               -- 生效日期
    CREATE_TIME     DATE,
    UPDATE_TIME     DATE,
    CONSTRAINT PK_REFERENCE_DICT PRIMARY KEY (ID)
);

COMMENT ON TABLE  DG_REFERENCE_DICT IS '参考数据码表';
COMMENT ON COLUMN DG_REFERENCE_DICT.CODE           IS '码表编码';
COMMENT ON COLUMN DG_REFERENCE_DICT.NAME           IS '码表名称';
COMMENT ON COLUMN DG_REFERENCE_DICT.SYSTEM_CODE    IS '所属系统编码';
COMMENT ON COLUMN DG_REFERENCE_DICT.SYSTEM_NAME    IS '所属系统名称';
COMMENT ON COLUMN DG_REFERENCE_DICT.DESCRIPTION    IS '描述';
COMMENT ON COLUMN DG_REFERENCE_DICT.STATUS         IS '状态';
COMMENT ON COLUMN DG_REFERENCE_DICT.ENABLED        IS '启用标志';
COMMENT ON COLUMN DG_REFERENCE_DICT.EFFECTIVE_DATE IS '生效日期';

-- ---------------------------------------------------------------------
-- 3. 参考数据码值（对齐前端 ReferenceValueView.dictValuesMap 字段）
-- ---------------------------------------------------------------------
CREATE TABLE DG_REFERENCE_VALUE (
    ID              NUMBER(19)      NOT NULL,
    DICT_ID         NUMBER(19)      NOT NULL,   -- 关联码表 ID（DG_REFERENCE_DICT.ID）
    CODE            VARCHAR2(64)    NOT NULL,   -- 码值编码（如 M）
    NAME            VARCHAR2(200)   NOT NULL,   -- 码值名称
    EN_NAME         VARCHAR2(200),              -- 英文名称
    DESCRIPTION     VARCHAR2(1000),             -- 描述
    STATUS          NUMBER(1)       DEFAULT 1,  -- 状态 1-启用 0-停用
    SORT_ORDER      NUMBER(10),                 -- 排序
    EFFECTIVE_DATE  VARCHAR2(32),               -- 生效日期
    EXPIRE_DATE     VARCHAR2(32),               -- 失效日期
    CONSTRAINT PK_REFERENCE_VALUE PRIMARY KEY (ID)
);

COMMENT ON TABLE  DG_REFERENCE_VALUE IS '参考数据码值';
COMMENT ON COLUMN DG_REFERENCE_VALUE.DICT_ID        IS '关联码表 ID';
COMMENT ON COLUMN DG_REFERENCE_VALUE.CODE           IS '码值编码';
COMMENT ON COLUMN DG_REFERENCE_VALUE.NAME           IS '码值名称';
COMMENT ON COLUMN DG_REFERENCE_VALUE.EN_NAME        IS '英文名称';
COMMENT ON COLUMN DG_REFERENCE_VALUE.DESCRIPTION    IS '描述';
COMMENT ON COLUMN DG_REFERENCE_VALUE.STATUS         IS '状态';
COMMENT ON COLUMN DG_REFERENCE_VALUE.SORT_ORDER     IS '排序';
COMMENT ON COLUMN DG_REFERENCE_VALUE.EFFECTIVE_DATE IS '生效日期';
COMMENT ON COLUMN DG_REFERENCE_VALUE.EXPIRE_DATE    IS '失效日期';

-- ---------------------------------------------------------------------
-- 4. 主键序列
-- ---------------------------------------------------------------------
CREATE SEQUENCE SEQ_DG_DATA_ELEMENT    START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE SEQ_DG_REFERENCE_DICT  START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE SEQ_DG_REFERENCE_VALUE START WITH 1 INCREMENT BY 1 NOCACHE;

COMMIT;
