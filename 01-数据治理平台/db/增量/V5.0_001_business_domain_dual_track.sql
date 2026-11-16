-- =====================================================================
-- 航枢平台 V5.0 业务域双轨改造 DDL
-- 变更内容：DG_BUSINESS_DOMAIN 表新增 nodeType 和 trackType 字段
-- 执行日期：2026-08-01
-- =====================================================================

-- 1. 新增节点类型字段
ALTER TABLE DG_BUSINESS_DOMAIN ADD (
    NODE_TYPE VARCHAR2(20) DEFAULT 'DOMAIN' NOT NULL
);

COMMENT ON COLUMN DG_BUSINESS_DOMAIN.NODE_TYPE IS '节点类型：DOMAIN-业务域, FLOW_GROUP-流程组, FLOW-流程, SUBJECT-主题域, TOPIC-数据主题, ENTITY-数据实体';

-- 2. 新增轨道类型字段
ALTER TABLE DG_BUSINESS_DOMAIN ADD (
    TRACK_TYPE VARCHAR2(10) DEFAULT 'UNDEFINED' NOT NULL
);

COMMENT ON COLUMN DG_BUSINESS_DOMAIN.TRACK_TYPE IS '轨道类型：PROCESS-流程化轨道, SUBJECT-非流程化轨道, UNDEFINED-未指定(顶层业务域)';

-- 3. 添加检查约束（确保类型值合法）
ALTER TABLE DG_BUSINESS_DOMAIN ADD CONSTRAINT CK_BD_NODE_TYPE
    CHECK (NODE_TYPE IN ('DOMAIN', 'FLOW_GROUP', 'FLOW', 'SUBJECT', 'TOPIC', 'ENTITY'));

ALTER TABLE DG_BUSINESS_DOMAIN ADD CONSTRAINT CK_BD_TRACK_TYPE
    CHECK (TRACK_TYPE IN ('PROCESS', 'SUBJECT', 'UNDEFINED'));

-- =====================================================================
-- 存量数据迁移（默认值，后续由管理员调整）
-- =====================================================================

-- 顶层节点（PARENT_ID IS NULL）默认为业务域 + 未指定轨道
UPDATE DG_BUSINESS_DOMAIN
   SET NODE_TYPE = 'DOMAIN',
       TRACK_TYPE = 'UNDEFINED'
 WHERE PARENT_ID IS NULL;

-- 非顶层节点默认为非流程化轨道的 SUBJECT（待管理员细化）
UPDATE DG_BUSINESS_DOMAIN
   SET NODE_TYPE = 'SUBJECT',
       TRACK_TYPE = 'SUBJECT'
 WHERE PARENT_ID IS NOT NULL
   AND NODE_TYPE IS NULL;

COMMIT;

-- =====================================================================
-- 样本数据（航空制造场景）
-- =====================================================================

-- L1 业务域
INSERT INTO DG_BUSINESS_DOMAIN (ID, DOMAIN_CODE, DOMAIN_NAME, DESCRIPTION, PARENT_ID, OWNER_USER, SORT_ORDER, NODE_TYPE, TRACK_TYPE, CREATE_TIME, CREATE_BY)
VALUES (BD_SEQ.NEXTVAL, 'MANUFACTURE', '生产制造域', '航空产品生产制造全流程相关数据', NULL, 'zhangwei', 1, 'DOMAIN', 'UNDEFINED', SYSDATE, 'admin');

INSERT INTO DG_BUSINESS_DOMAIN (ID, DOMAIN_CODE, DOMAIN_NAME, DESCRIPTION, PARENT_ID, OWNER_USER, SORT_ORDER, NODE_TYPE, TRACK_TYPE, CREATE_TIME, CREATE_BY)
VALUES (BD_SEQ.NEXTVAL, 'QUALITY', '质量管理域', '产品质量检验与质量追溯相关数据', NULL, 'liqiang', 2, 'DOMAIN', 'UNDEFINED', SYSDATE, 'admin');

INSERT INTO DG_BUSINESS_DOMAIN (ID, DOMAIN_CODE, DOMAIN_NAME, DESCRIPTION, PARENT_ID, OWNER_USER, SORT_ORDER, NODE_TYPE, TRACK_TYPE, CREATE_TIME, CREATE_BY)
VALUES (BD_SEQ.NEXTVAL, 'SUPPLY', '供应链域', '物料采购、供应商管理、仓储物流数据', NULL, 'wanghao', 3, 'DOMAIN', 'UNDEFINED', SYSDATE, 'admin');

COMMIT;
