-- =====================================================================
-- 航枢平台 V5.7 表元数据 TABLE_NAME 唯一约束
-- 背景：DG_TABLE_BUSINESS_META 无 schema 列，表名是业务唯一键
--       （findByTableName 只返回单条；存在重复行时会抛 TooManyResultsException）。
--       saveTableMeta 采用「先查后写」，并发下会插入重复行，故补唯一索引兜底。
-- 执行日期：2026-11-06
-- =====================================================================

-- 0. 前置检查（先手工执行，确认无重复再跑本脚本；有重复请先合并/删除）
-- SELECT TABLE_NAME, COUNT(*) AS CNT
--   FROM DG_TABLE_BUSINESS_META
--  GROUP BY TABLE_NAME
-- HAVING COUNT(*) > 1;

-- 1. 先建唯一索引：若存在重复表名，本语句会失败（ORA-01452），
--    此时旧的非唯一索引 IDX_TBM_TABLE_NAME 仍然有效，不影响线上。
CREATE UNIQUE INDEX UK_TBM_TABLE_NAME ON DG_TABLE_BUSINESS_META (TABLE_NAME);

-- 2. 唯一索引建成后，删除 V5.1_006 创建的非唯一索引（同列冗余）
BEGIN
    EXECUTE IMMEDIATE 'DROP INDEX IDX_TBM_TABLE_NAME';
EXCEPTION
    WHEN OTHERS THEN NULL; -- 索引不存在时忽略
END;
/

COMMIT;
