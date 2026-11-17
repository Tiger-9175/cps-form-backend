-- ============================================================================
--  V5.9_008_align_asset_level.sql
--  对齐「表元数据」与「业务对象」两侧的资产等级口径（P1）
--
--  ★ 背景（2026-11-13 核实 P1 时发现两个缺陷）：
--
--  缺陷 1：分级打标「表元数据口径」的双写命中不了业务对象
--    TableBusinessMetaService#batchUpdateAssetLevel 会双写资产等级，
--    但 BusinessObjectMapper#updateAssetLevelByTableMetaIds 原实现只用
--    DG_BUSINESS_OBJECT_TABLE 关联表定位业务对象。而该表长期为 0 条
--    （P0 同步建立的 616 个资产只写了 DG_BUSINESS_OBJECT，
--      BUSINESS_CODE = TABLE_NAME 建立了逻辑关联，但未写关联表），
--    结果：打标时业务对象等级一条都更新不到。
--    → 已在 XML 中改为「BUSINESS_CODE 匹配 OR 关联表匹配」双通道取并集。
--
--  缺陷 2：分级打标「业务对象口径」不反写元数据
--    AssetClassificationServiceImpl#batchApply 只更新 DG_BUSINESS_OBJECT，
--    不回写 DG_TABLE_BUSINESS_META，导致元数据工作台显示旧等级、
--    治理评分（读元数据表）与实际资产等级不一致。
--    → 已在 Service 中补反向同步（按 BUSINESS_CODE = TABLE_NAME）。
--
--  本脚本处理历史遗留：P0 同步时资产侧对空等级给了默认 'NORMAL'，
--  而元数据侧仍有 24 条为 NULL，造成 24 对口径不一致。此处对齐。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：只处理 ASSET_LEVEL IS NULL 的行
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 100
SET LINESIZE 150

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  n NUMBER;
BEGIN
  SELECT COUNT(*) INTO n FROM DG_TABLE_BUSINESS_META WHERE ASSET_LEVEL IS NULL;
  DBMS_OUTPUT.PUT_LINE('元数据侧空等级: ' || n || ' 条');

  UPDATE DG_TABLE_BUSINESS_META
     SET ASSET_LEVEL = 'NORMAL',
         UPDATE_TIME = SYSDATE,
         UPDATE_BY  = 'ALIGN_ASSET_LEVEL'
   WHERE ASSET_LEVEL IS NULL;
  n := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('本次对齐: ' || n || ' 条');
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：两表口径一致性（期望 不一致数 = 0）
PROMPT ============================================================
SELECT COUNT(*) AS 配对总数,
       SUM(CASE WHEN NVL(m.ASSET_LEVEL,'~') <> NVL(o.ASSET_LEVEL,'~') THEN 1 ELSE 0 END) AS 不一致数
  FROM DG_TABLE_BUSINESS_META m
  JOIN DG_BUSINESS_OBJECT o ON o.BUSINESS_CODE = m.TABLE_NAME;

PROMPT
PROMPT  回滚：
PROMPT    UPDATE DG_TABLE_BUSINESS_META SET ASSET_LEVEL = NULL
PROMPT     WHERE UPDATE_BY = 'ALIGN_ASSET_LEVEL';
PROMPT ============================================================

EXIT
