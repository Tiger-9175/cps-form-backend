-- ============================================================================
--  V1.2_001_result_cockpit.sql
--  「成果概览 / 成果驾驶舱」预聚合快照表
--
--  执行身份：LCQD（与成果共享平台同库）
--  幂等：可重复执行
--  设计要点：
--    · 驾驶舱不做实时 GROUP BY，改读快照，一次查询返回全部区块
--    · 窄表设计：区块增长靠加行，不动表结构
--    · 双视角（BUSINESS / ADMIN）同表不同 PERSPECTIVE
--    · 只保留最近 3 批，由刷新逻辑清理
-- ============================================================================
SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED

DECLARE
  -- 建对象（已存在则跳过）
  PROCEDURE ddl(p VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p;
  EXCEPTION
    WHEN OTHERS THEN
      IF SQLCODE = -955 THEN NULL;        -- ORA-00955: 名称已被现有对象占用
      ELSE RAISE;
      END IF;
  END;

  -- 建索引（已存在或列重复则跳过）
  PROCEDURE ddl_idx(p VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p;
  EXCEPTION
    WHEN OTHERS THEN
      IF SQLCODE IN (-955, -1408) THEN NULL;
      ELSE RAISE;
      END IF;
  END;

BEGIN
  --------------------------------------------------------------------------
  -- 1. 序列
  --------------------------------------------------------------------------
  ddl(q'[CREATE SEQUENCE SEQ_RS_STAT_SNAPSHOT START WITH 1 INCREMENT BY 1 NOCACHE]');

  --------------------------------------------------------------------------
  -- 2. 预聚合快照表
  --    一行 = 某个批次 × 某个视角 × 某个区块 × 某个维度 × 某个指标
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE RS_STAT_SNAPSHOT (
    ID                NUMBER(19)    NOT NULL,
    SNAPSHOT_NO       VARCHAR2(32)  NOT NULL,
    PERSPECTIVE       VARCHAR2(16)  NOT NULL,
    BLOCK_CODE        VARCHAR2(32)  NOT NULL,
    DIM_KEY           VARCHAR2(200),
    DIM_LABEL         VARCHAR2(500),
    METRIC_CODE       VARCHAR2(32)  NOT NULL,
    METRIC_VALUE_NUM  NUMBER(19,4),
    METRIC_VALUE_TEXT VARCHAR2(500),
    EXT_ATTR          VARCHAR2(200),
    SORT_NO           NUMBER(10)    DEFAULT 0,
    CREATE_TIME       DATE          DEFAULT SYSDATE,
    CONSTRAINT PK_RS_STAT_SNAPSHOT PRIMARY KEY (ID),
    CONSTRAINT CK_RS_STAT_PERS     CHECK (PERSPECTIVE IN ('BUSINESS','ADMIN'))
  )]');

  --------------------------------------------------------------------------
  -- 3. 索引
  --------------------------------------------------------------------------
  -- 驾驶舱读取：按视角 + 批次一次取全量
  ddl_idx(q'[CREATE INDEX IDX_RS_STAT_SNAP ON RS_STAT_SNAPSHOT (PERSPECTIVE, SNAPSHOT_NO, BLOCK_CODE)]');

  -- 快照生成：按「删除标记 + 状态 + 生效时间」过滤/分组
  --   现有 IDX_RESULT_RECORD_CAT 前导列是 CATEGORY_ID，不带分类时用不上
  ddl_idx(q'[CREATE INDEX IDX_RS_RECORD_PUB ON RS_RECORD (DEL_FLAG, STATUS, PUBLISH_TIME)]');

  --------------------------------------------------------------------------
  -- 4. 口径视图：所有看板指标的唯一数据源
  --
  --   ★ 关键设计：把「未删除 + 生效时间」固化成视图，
  --     让 K2(本年新增) 与 趋势 在结构上不可能不一致
  --     （两者都基于 EFFECTIVE_TIME，不靠人记口径）
  --------------------------------------------------------------------------
  EXECUTE IMMEDIATE q'[CREATE OR REPLACE VIEW V_RS_RECORD_EFFECTIVE AS
    SELECT R.ID,
           R.CATEGORY_ID,
           R.CATEGORY_CODE,
           R.STATUS,
           R.RESULT_CODE,
           R.RESULT_NAME,
           R.YEAR_NO,
           R.OWNER_USER,
           R.OWNER_ORG,
           R.EXTERNAL_ID,
           R.CREATE_TIME,
           R.UPDATE_TIME,
           NVL(R.PUBLISH_TIME, R.CREATE_TIME) AS EFFECTIVE_TIME
      FROM RS_RECORD R
     WHERE R.DEL_FLAG = '0']';

  -- 未映射字段的人工补填统计（可选，管理视角「待完善」用）
  ddl_idx(q'[CREATE INDEX IDX_RS_RECORD_UPD ON RS_RECORD (DEL_FLAG, UPDATE_TIME)]');
END;
/

-- ============================================================================
--  注释
-- ============================================================================
COMMENT ON TABLE  RS_STAT_SNAPSHOT IS '成果概览预聚合快照（按批次存储全部看板区块，只保留最近 3 批）';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.SNAPSHOT_NO   IS '批次号 yyyyMMddHHmmss，同一次刷新共享';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.PERSPECTIVE   IS '视角：BUSINESS=业务端（仅已发布）/ ADMIN=管理端（含草稿）';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.BLOCK_CODE    IS '区块：KPI/DIST_CATEGORY/DIST_YEAR/DIST_ORG/DIST_OWNER/TREND/QUALITY/SOURCE_MIX';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.DIM_KEY       IS '维度键：分类ID / 年份 / 月份 yyyy-MM / 单位名 / 字段键';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.DIM_LABEL     IS '维度展示名';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.METRIC_CODE   IS '指标：TOTAL/NEW_YEAR/CAT_CNT/ORG_CNT/ATT_CNT/PENDING_PUB/PENDING_FILL/FILLED/RATE/CUM';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.METRIC_VALUE_NUM  IS '指标数值';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.METRIC_VALUE_TEXT IS '指标文本（非数值型指标用）';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.EXT_ATTR      IS '扩展属性：分类区块存 LEAF/SELF（末级 / 有子节点的本级直属）';
COMMENT ON COLUMN RS_STAT_SNAPSHOT.SORT_NO       IS '展示排序';

-- ============================================================================
--  自检
-- ============================================================================
PROMPT
PROMPT ============================================================
PROMPT  自检1：新表（期望 1 行）
PROMPT ============================================================
SELECT TABLE_NAME, NUM_ROWS, LAST_ANALYZED
  FROM USER_TABLES WHERE TABLE_NAME = 'RS_STAT_SNAPSHOT';

PROMPT
PROMPT ============================================================
PROMPT  自检2：新序列（期望 1 行）
PROMPT ============================================================
SELECT SEQUENCE_NAME, LAST_NUMBER FROM USER_SEQUENCES
 WHERE SEQUENCE_NAME = 'SEQ_RS_STAT_SNAPSHOT';

PROMPT
PROMPT ============================================================
PROMPT  自检3：索引（期望 3 行，状态 VALID）
PROMPT ============================================================
SELECT INDEX_NAME, TABLE_NAME, UNIQUENESS, STATUS
  FROM USER_INDEXES
 WHERE INDEX_NAME IN ('IDX_RS_STAT_SNAP','IDX_RS_RECORD_PUB','IDX_RS_RECORD_UPD')
 ORDER BY INDEX_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检4：快照表列数（期望 12 列）
PROMPT ============================================================
SELECT COUNT(*) AS COL_CNT FROM USER_TAB_COLUMNS WHERE TABLE_NAME = 'RS_STAT_SNAPSHOT';

PROMPT
PROMPT ============================================================
PROMPT  自检5：口径视图（期望 1 行，STATUS=VALID）
PROMPT ============================================================
SELECT OBJECT_NAME, OBJECT_TYPE, STATUS
  FROM USER_OBJECTS WHERE OBJECT_NAME = 'V_RS_RECORD_EFFECTIVE';

EXIT
