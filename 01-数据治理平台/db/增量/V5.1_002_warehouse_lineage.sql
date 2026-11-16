-- =====================================================================
-- 航枢平台 V5.1 Phase D：数仓分层血缘管理
-- DG_WAREHOUSE_LINEAGE（分层血缘关系表）
-- 执行日期：2026-08-02
-- 说明：存储 ETL 任务级别的表级+列级血缘关系，
--       支持 SQL 自动解析采集 + 人工补充双轨。
--       每行记录一个 ETL 任务的源表→目标表映射，
--       COLUMN_MAPPING 以 JSON 存储列级映射关系。
-- =====================================================================

-- ============================================================
-- Phase D: 分层血缘关系表
-- ============================================================
CREATE TABLE DG_WAREHOUSE_LINEAGE (
    ID              NUMBER PRIMARY KEY,
    SOURCE_TABLE_ID NUMBER,                               -- 源表ID（关联 DG_TABLE_BUSINESS_META.ID）
    SOURCE_TABLE    VARCHAR2(100) NOT NULL,               -- 源表名（上游/数据来源）
    TARGET_TABLE_ID NUMBER,                               -- 目标表ID（关联 DG_TABLE_BUSINESS_META.ID）
    TARGET_TABLE    VARCHAR2(100) NOT NULL,               -- 目标表名（下游/数据产出）
    SOURCE_LAYER    VARCHAR2(10),                         -- 源表分层（ODS/DWD/DWS/DIM/ADS）
    TARGET_LAYER    VARCHAR2(10),                         -- 目标表分层（ODS/DWD/DWS/DIM/ADS）
    RELATION_TYPE   VARCHAR2(20) DEFAULT 'ETL',           -- 关系类型：ETL/VIEW/PROCEDURE/SQL_PARSE/MANUAL
    TASK_NAME       VARCHAR2(200),                        -- ETL 任务名称
    COLUMN_MAPPING  CLOB,                                 -- 列级映射（JSON）：[{"sourceCol":"","targetCol":""}]
    CONFIDENCE      NUMBER(3,2) DEFAULT 0.90,             -- 置信度（0-1）
    SOURCE          VARCHAR2(50) DEFAULT 'AUTO_PARSE',    -- 来源：AUTO_PARSE/MANUAL/FK_INFER/NAME_INFER
    REMARK          VARCHAR2(500),                        -- 备注
    IS_VALID        NUMBER DEFAULT 1,                     -- 是否有效（1是/0否）
    IS_VERIFIED     NUMBER DEFAULT 0,                     -- 是否已验证（1是/0否，人工确认后置1）
    CREATE_TIME     DATE DEFAULT SYSDATE,
    UPDATE_TIME     DATE DEFAULT SYSDATE
);

COMMENT ON TABLE DG_WAREHOUSE_LINEAGE IS '数仓分层血缘关系表';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.SOURCE_TABLE IS '源表名（上游/数据来源）';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.TARGET_TABLE IS '目标表名（下游/数据产出）';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.SOURCE_LAYER IS '源表分层（ODS/DWD/DWS/DIM/ADS）';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.TARGET_LAYER IS '目标表分层（ODS/DWD/DWS/DIM/ADS）';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.RELATION_TYPE IS '关系类型：ETL/VIEW/PROCEDURE/SQL_PARSE/MANUAL';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.TASK_NAME IS 'ETL 任务名称';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.COLUMN_MAPPING IS '列级映射（JSON数组）：[{"sourceCol":"col_a","targetCol":"col_b"}]';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.CONFIDENCE IS '置信度（0-1，AUTO_PARSE默认0.90，MANUAL=1.00）';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.SOURCE IS '血缘来源：AUTO_PARSE(自动解析)/MANUAL(人工配置)/FK_INFER(外键推断)/NAME_INFER(命名推断)';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.IS_VALID IS '是否有效（1是/0否）';
COMMENT ON COLUMN DG_WAREHOUSE_LINEAGE.IS_VERIFIED IS '是否已验证（1是/0否，人工确认后置1）';

-- 序列
CREATE SEQUENCE SEQ_DG_WAREHOUSE_LINEAGE START WITH 1 INCREMENT BY 1 NOCACHE;

-- 索引
CREATE INDEX IDX_WL_SOURCE_TABLE ON DG_WAREHOUSE_LINEAGE(SOURCE_TABLE);
CREATE INDEX IDX_WL_TARGET_TABLE ON DG_WAREHOUSE_LINEAGE(TARGET_TABLE);
CREATE INDEX IDX_WL_TASK_NAME ON DG_WAREHOUSE_LINEAGE(TASK_NAME);
CREATE INDEX IDX_WL_SOURCE ON DG_WAREHOUSE_LINEAGE(SOURCE);

-- ============================================================
-- 从现有 DG_TABLE_RELATION_CONFIG（APPROVED 状态）回填初始数据
-- 将已有人工配置和自动发现的关系迁移到 DG_WAREHOUSE_LINEAGE
-- 注意：DG_TABLE_RELATION_CONFIG 无 IS_DELETED 列、DG_TABLE_BUSINESS_META 无 LAYER_TYPE 列，
--       故此处不再引用这两个字段，避免 ORA-00904。
-- ============================================================
INSERT INTO DG_WAREHOUSE_LINEAGE (
    ID, SOURCE_TABLE, TARGET_TABLE,
    RELATION_TYPE, TASK_NAME, COLUMN_MAPPING,
    CONFIDENCE, SOURCE, IS_VALID, IS_VERIFIED, REMARK
)
SELECT
    SEQ_DG_WAREHOUSE_LINEAGE.NEXTVAL,
    r.PARENT_TABLE,
    r.CHILD_TABLE,
    NVL(r.RELATION_TYPE, 'MANUAL'),
    NULL,
    CASE WHEN r.PARENT_COLUMN IS NOT NULL AND r.CHILD_COLUMN IS NOT NULL
         THEN '[{"sourceCol":"' || r.PARENT_COLUMN || '","targetCol":"' || r.CHILD_COLUMN || '"}]'
         ELSE NULL
    END,
    NVL(r.CONFIDENCE, 0.90),
    NVL(r.SOURCE, 'MANUAL'),
    1,
    CASE WHEN r.STATUS = 'APPROVED' THEN 1 ELSE 0 END,
    'V5.1 从 DG_TABLE_RELATION_CONFIG 迁移'
FROM DG_TABLE_RELATION_CONFIG r
WHERE r.STATUS IN ('APPROVED', 'PENDING')
  AND NOT EXISTS (
    SELECT 1 FROM DG_WAREHOUSE_LINEAGE wl
    WHERE wl.SOURCE_TABLE = r.PARENT_TABLE
      AND wl.TARGET_TABLE = r.CHILD_TABLE
  );
