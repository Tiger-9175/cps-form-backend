-- =====================================================================
-- 航枢平台 V5.7 业务对象「负责人姓名」冗余列
-- 背景：DG_BUSINESS_OBJECT 只有 OWNER_USER_ID（用户ID），资产目录/资产盘点
--       的「负责人」列无法显示姓名（项目内无统一用户表，其它业务表均采用
--       「ID + 姓名」冗余列的既有做法，如 DG_ASSET_OWNERSHIP.HOLDING_USER_NAME）。
-- 执行日期：2026-11-06
-- =====================================================================

ALTER TABLE DG_BUSINESS_OBJECT ADD (
    OWNER_USER_NAME VARCHAR2(100)
);

COMMENT ON COLUMN DG_BUSINESS_OBJECT.OWNER_USER_NAME IS '责任人姓名（冗余列，与 OWNER_USER_ID 同步维护）';

COMMIT;

-- 存量数据回填：从权属表反查姓名（仅回填为空且有姓名的记录，不会覆盖已有值）
UPDATE DG_BUSINESS_OBJECT O
   SET O.OWNER_USER_NAME = (
         SELECT MAX(H.HOLDING_USER_NAME)
           FROM DG_ASSET_OWNERSHIP H
          WHERE H.BUSINESS_OBJECT_ID = O.ID
            AND H.HOLDING_USER_NAME IS NOT NULL)
 WHERE O.OWNER_USER_NAME IS NULL
   AND EXISTS (SELECT 1
                 FROM DG_ASSET_OWNERSHIP H2
                WHERE H2.BUSINESS_OBJECT_ID = O.ID
                  AND H2.HOLDING_USER_NAME IS NOT NULL);

COMMIT;
