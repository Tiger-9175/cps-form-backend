-- =====================================================================
-- 航枢平台 V5.5：物理模型字段锁定（派生字段溯源）
-- 为物理表/字段增加逻辑模型溯源字段，用于物理侧对派生字段做语义锁定
-- 执行日期：2026-08-16
-- =====================================================================

-- DG_DM_MODEL_TABLE 增加来源逻辑表ID
ALTER TABLE DG_DM_MODEL_TABLE ADD SOURCE_TABLE_ID NUMBER;
COMMENT ON COLUMN DG_DM_MODEL_TABLE.SOURCE_TABLE_ID IS '来源逻辑表ID（派生自逻辑模型时写入，NULL表示物理自建表）';

-- DG_DM_MODEL_FIELD 增加字段锚点键 与 来源逻辑字段ID
ALTER TABLE DG_DM_MODEL_FIELD ADD ANCHOR_KEY VARCHAR2(200);
ALTER TABLE DG_DM_MODEL_FIELD ADD SOURCE_FIELD_ID NUMBER;
COMMENT ON COLUMN DG_DM_MODEL_FIELD.ANCHOR_KEY IS '字段锚点键（tableName.columnName），下游模块引用';
COMMENT ON COLUMN DG_DM_MODEL_FIELD.SOURCE_FIELD_ID IS '来源逻辑字段ID（派生自逻辑模型时写入，用于字段锁定）';

COMMIT;
