-- =============================================================================
-- 数据流向地图性能优化索引补丁
-- 版本：V5.1_006
-- 文件：V5.1_006_flowmap_perf_indexes.sql
-- 用途：为「数据流向地图 / 血缘增强关系」链路的三个高频查询补索引：
--       1) IDX_TBM_TABLE_NAME    : DG_TABLE_BUSINESS_META(TABLE_NAME)
--          —— TableBusinessMetaMapper.findByTableName（等值查询）及批量载入层类型
--       2) IDX_TRC_STATUS        : DG_TABLE_RELATION_CONFIG(STATUS)
--          —— LineageMapper.findApprovedRelationsWithConfidence 的 STATUS='APPROVED' 筛选
--       3) IDX_SCL_RELATION_TIME : DG_SAMPLING_CHECK_LOG(RELATION_ID, CHECK_TIME)
--          —— LineageMapper 的 ROW_NUMBER() OVER (PARTITION BY RELATION_ID ORDER BY CHECK_TIME DESC)
-- 执行者：数据治理后端部署脚本（由 DBA / 部署人员在业务 schema 下执行一次）
-- 幂等性：全部使用 PL/SQL 守卫块，先查 ALL_INDEXES 判存在，已存在则跳过，可重复执行。
--         不使用 DROP / 不使用 RESTART，避免影响生产水位与数据。
-- 索引类型：全部 NONUNIQUE（TABLE_NAME 内网是否唯一未知，建 UNIQUE 可能直接失败）。
-- 注意：ALL_INDEXES ... OWNER = USER 跟随登录用户；若目标表不在登录用户 schema 下，
--       需将 OWNER = USER 调整为显式 owner（例如 OWNER = 'LCQD'）。
-- =============================================================================

-- 1) DG_TABLE_BUSINESS_META(TABLE_NAME)
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM ALL_INDEXES WHERE OWNER = USER AND INDEX_NAME = 'IDX_TBM_TABLE_NAME';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX IDX_TBM_TABLE_NAME ON DG_TABLE_BUSINESS_META (TABLE_NAME)';
  END IF;
END;
/

-- 2) DG_TABLE_RELATION_CONFIG(STATUS)
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM ALL_INDEXES WHERE OWNER = USER AND INDEX_NAME = 'IDX_TRC_STATUS';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX IDX_TRC_STATUS ON DG_TABLE_RELATION_CONFIG (STATUS)';
  END IF;
END;
/

-- 3) DG_SAMPLING_CHECK_LOG(RELATION_ID, CHECK_TIME)
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM ALL_INDEXES WHERE OWNER = USER AND INDEX_NAME = 'IDX_SCL_RELATION_TIME';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX IDX_SCL_RELATION_TIME ON DG_SAMPLING_CHECK_LOG (RELATION_ID, CHECK_TIME)';
  END IF;
END;
/
