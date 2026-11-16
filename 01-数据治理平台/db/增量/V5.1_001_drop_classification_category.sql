-- =====================================================================
-- 航枢平台 V5.1 清理脚本
-- 变更内容：
--   1. 删除已废弃的 DG_CLASSIFICATION_CATEGORY 表（行业业务分类，V5.0 已废弃）
--   2. 删除表上的索引和序列（存在则删除，不存在则忽略）
-- 执行日期：2026-08-01
-- 关联变更：
--   - 后端删除：ClassificationCategory 实体/DAO/Mapper/Service/Controller/DTO
--   - 前端删除：ClassificationCategoryManage.vue，从 ClassificationMainView.vue 移除 ② Tab
--   - 数据迁移：V5.0_007 已将列级 SENSITIVE_LEVEL 迁移到 SECURITY_CATEGORY + SECURITY_LEVEL（GB/T 43697）
-- =====================================================================

-- 1. 删除索引（存在则删除）
BEGIN
    EXECUTE IMMEDIATE 'DROP INDEX IDX_CLASS_CATEGORY_PARENT';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -1418 THEN  -- ORA-01418: index does not exist
            RAISE;
        END IF;
END;
/

BEGIN
    EXECUTE IMMEDIATE 'DROP INDEX IDX_CLASS_CATEGORY_CODE';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -1418 THEN
            RAISE;
        END IF;
END;
/

-- 2. 删除序列（存在则删除）
BEGIN
    EXECUTE IMMEDIATE 'DROP SEQUENCE SEQ_DG_CLASSIFICATION_CATEGORY';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -2289 THEN  -- ORA-02289: sequence does not exist
            RAISE;
        END IF;
END;
/

-- 3. 删除表（存在则删除）
BEGIN
    EXECUTE IMMEDIATE 'DROP TABLE DG_CLASSIFICATION_CATEGORY CASCADE CONSTRAINTS';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -942 THEN  -- ORA-00942: table or view does not exist
            RAISE;
        END IF;
END;
/

COMMIT;
