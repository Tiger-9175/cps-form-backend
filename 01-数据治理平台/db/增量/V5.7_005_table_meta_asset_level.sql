-- =====================================================================
-- 航枢平台 V5.7 表元数据「资产等级」列
-- 背景：「分级打标」页支持两种打标口径（业务对象 / 表元数据）。
--       业务对象的等级存在 DG_BUSINESS_OBJECT.ASSET_LEVEL（已有）；
--       表元数据此前无等级列，导致表级打标的「资产等级」无法落库。
-- 执行日期：2026-11-07
-- =====================================================================

ALTER TABLE DG_TABLE_BUSINESS_META ADD (
    ASSET_LEVEL VARCHAR2(32)
);

COMMENT ON COLUMN DG_TABLE_BUSINESS_META.ASSET_LEVEL IS '资产等级（CORE/IMPORTANT/NORMAL，分级打标页表级口径）';

COMMIT;

-- 可选：以业务对象的等级回填同表名的表元数据（仅填空值）
-- UPDATE DG_TABLE_BUSINESS_META T
--    SET T.ASSET_LEVEL = (
--          SELECT MAX(O.ASSET_LEVEL)
--            FROM DG_BUSINESS_OBJECT O
--            JOIN DG_BUSINESS_OBJECT_TABLE OT ON OT.BUSINESS_OBJECT_ID = O.ID
--           WHERE UPPER(OT.TABLE_NAME) = UPPER(T.TABLE_NAME)
--             AND O.ASSET_LEVEL IS NOT NULL)
--  WHERE T.ASSET_LEVEL IS NULL
--    AND EXISTS (SELECT 1
--                  FROM DG_BUSINESS_OBJECT O2
--                  JOIN DG_BUSINESS_OBJECT_TABLE OT2 ON OT2.BUSINESS_OBJECT_ID = O2.ID
--                 WHERE UPPER(OT2.TABLE_NAME) = UPPER(T.TABLE_NAME)
--                   AND O2.ASSET_LEVEL IS NOT NULL);
-- COMMIT;
