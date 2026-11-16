-- ============================================================================
--  V1.1_001_result_sync.sql
--  成果信息共享查询平台 · 数据同步（SQL 映射采集）增量脚本
--
--  ★ 前置：必须先执行 V1.0_001_result_share_core.sql（RS_* 9 表 + 9 序列已存在）
--  ★ 执行身份：以 **LCQD 用户**直连目标库执行（与本平台 @DS("lcqd") 同一 schema）
--       sqlplus -S "LCQD/******@//host:1521/服务名" @V1.1_001_result_sync.sql
--
--  内容：
--    PART 1  序列 3 个
--    PART 2  新表 3 张：RS_SYNC_CONFIG / RS_SYNC_MAPPING / RS_SYNC_LOG
--    PART 3  存量表加列：RS_FIELD_DEF(+2) / RS_RECORD(+3)
--    PART 4  索引：UQ_RS_REC_SYNC（函数式幂等键，仅约束同步数据）+ 查询索引
--    PART 5  注释
--    PART 6  自检
--
--  幂等：CREATE 走 ddl() 捕获 ORA-00955；加列走 add_col() 先查 ALL_TAB_COLUMNS；
--        索引捕获 ORA-00955 / ORA-01408。**重复执行不报错、不重复建。**
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 500
SET LINESIZE 300

-- ===========================================================================
--  PART 1 ~ 4：序列 / 表 / 加列 / 索引
-- ===========================================================================
DECLARE
  -- 建对象：已存在（ORA-00955）静默跳过
  PROCEDURE ddl(p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
  EXCEPTION
    WHEN OTHERS THEN
      IF SQLCODE = -955 THEN
        DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-sync]: 已存在，跳过 -> '||SUBSTR(p_sql, 1, 60));
      ELSE
        RAISE;
      END IF;
  END;

  -- 建索引：ORA-00955（同名对象已存在）/ ORA-01408（同列已建索引）均视为已完成
  PROCEDURE ddl_idx(p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
  EXCEPTION
    WHEN OTHERS THEN
      IF SQLCODE IN (-955, -1408) THEN
        DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-sync-idx]: 已存在，跳过 -> '||SUBSTR(p_sql, 1, 60));
      ELSE
        RAISE;
      END IF;
  END;

  -- 加列：先查数据字典，避免猜错误码（ORA-01430）
  PROCEDURE add_col(p_tab VARCHAR2, p_col VARCHAR2, p_type VARCHAR2) IS
    v_cnt NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v_cnt
      FROM ALL_TAB_COLUMNS
     WHERE OWNER       = SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA')
       AND TABLE_NAME  = UPPER(p_tab)
       AND COLUMN_NAME = UPPER(p_col);
    IF v_cnt = 0 THEN
      EXECUTE IMMEDIATE 'ALTER TABLE '||p_tab||' ADD ('||p_col||' '||p_type||')';
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-sync]: 已加列 '||p_tab||'.'||p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-sync]: 列已存在，跳过 '||p_tab||'.'||p_col);
    END IF;
  END;
BEGIN
  --------------------------------------------------------------------------
  -- PART 1：序列（主键由 Oracle 序列 + MyBatis <selectKey order=BEFORE> 生成）
  --------------------------------------------------------------------------
  ddl(q'[CREATE SEQUENCE SEQ_RS_SYNC_CONFIG  START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_RS_SYNC_MAPPING START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_RS_SYNC_LOG     START WITH 1 INCREMENT BY 1 NOCACHE]');

  --------------------------------------------------------------------------
  -- PART 2-1：同步配置（一个成果类型最多一条）
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE RS_SYNC_CONFIG (
    ID               NUMBER(19)    NOT NULL,
    CATEGORY_ID      NUMBER(19)    NOT NULL,
    SOURCE_SQL       CLOB          NOT NULL,
    PK_EXPR          VARCHAR2(500) NOT NULL,
    WATERMARK_COLUMN VARCHAR2(128),
    LAST_WATERMARK   VARCHAR2(200),
    LAST_EXTERNAL_ID VARCHAR2(200),
    RECORD_STATUS    VARCHAR2(16)  DEFAULT 'DRAFT'   NOT NULL,
    MAX_ROWS         NUMBER(6)     DEFAULT 500       NOT NULL,
    STATUS           VARCHAR2(16)  DEFAULT 'ENABLED' NOT NULL,
    LAST_RUN_TIME    DATE,
    LAST_RESULT      VARCHAR2(500),
    REMARK           VARCHAR2(500),
    CREATE_TIME      DATE          DEFAULT SYSDATE,
    UPDATE_TIME      DATE,
    CREATE_BY        VARCHAR2(64),
    UPDATE_BY        VARCHAR2(64),
    CONSTRAINT PK_RS_SYNC_CONFIG     PRIMARY KEY (ID),
    CONSTRAINT UQ_RS_SYNC_CONFIG_CAT UNIQUE (CATEGORY_ID),
    CONSTRAINT FK_RS_SYNC_CFG_CAT    FOREIGN KEY (CATEGORY_ID) REFERENCES RS_CATEGORY (ID),
    CONSTRAINT CK_RS_SYNC_CFG_STATUS CHECK (STATUS IN ('ENABLED','DISABLED')),
    CONSTRAINT CK_RS_SYNC_CFG_RECST  CHECK (RECORD_STATUS IN ('DRAFT','PUBLISHED')),
    CONSTRAINT CK_RS_SYNC_CFG_MAXROW CHECK (MAX_ROWS BETWEEN 1 AND 5000)
  )]');

  --------------------------------------------------------------------------
  -- PART 2-2：源列 → 成果字段映射
  --   ★ IS_PK='1' 的行只用于生成 RS_RECORD.EXTERNAL_ID，可不落任何目标字段
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE RS_SYNC_MAPPING (
    ID            NUMBER(19)    NOT NULL,
    CONFIG_ID     NUMBER(19)    NOT NULL,
    SOURCE_COLUMN VARCHAR2(128) NOT NULL,
    FIELD_KEY     VARCHAR2(64),
    IS_PK         CHAR(1)       DEFAULT '0'    NOT NULL,
    SEMANTIC_ROLE VARCHAR2(16)  DEFAULT 'NONE' NOT NULL,
    SORT_NO       NUMBER(10)    DEFAULT 0,
    CREATE_TIME   DATE          DEFAULT SYSDATE,
    UPDATE_TIME   DATE,
    CONSTRAINT PK_RS_SYNC_MAPPING  PRIMARY KEY (ID),
    CONSTRAINT FK_RS_SYNC_MAP_CFG  FOREIGN KEY (CONFIG_ID) REFERENCES RS_SYNC_CONFIG (ID),
    CONSTRAINT UQ_RS_SYNC_MAP_COL  UNIQUE (CONFIG_ID, SOURCE_COLUMN),
    CONSTRAINT UQ_RS_SYNC_MAP_FLD  UNIQUE (CONFIG_ID, FIELD_KEY),
    CONSTRAINT CK_RS_SYNC_MAP_PK   CHECK (IS_PK IN ('0','1')),
    CONSTRAINT CK_RS_SYNC_MAP_ROLE CHECK (SEMANTIC_ROLE IN ('CODE','NAME','YEAR','OWNER','ORG','NONE')),
    CONSTRAINT CK_RS_SYNC_MAP_FK   CHECK (IS_PK = '1' OR FIELD_KEY IS NOT NULL)
  )]');

  --------------------------------------------------------------------------
  -- PART 2-3：同步日志
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE RS_SYNC_LOG (
    ID             NUMBER(19) NOT NULL,
    CONFIG_ID      NUMBER(19),
    CATEGORY_ID    NUMBER(19),
    OPERATOR       VARCHAR2(64),
    ROWS_READ      NUMBER(10) DEFAULT 0,
    INSERTED       NUMBER(10) DEFAULT 0,
    UPDATED        NUMBER(10) DEFAULT 0,
    SKIPPED        NUMBER(10) DEFAULT 0,
    FAILED         NUMBER(10) DEFAULT 0,
    ELAPSED_MS     NUMBER(10),
    WATERMARK_FROM VARCHAR2(200),
    WATERMARK_TO   VARCHAR2(200),
    RESULT_STATUS  VARCHAR2(16),
    ERROR_MSG      VARCHAR2(2000),
    RUN_TIME       DATE DEFAULT SYSDATE,
    CONSTRAINT PK_RS_SYNC_LOG   PRIMARY KEY (ID),
    CONSTRAINT CK_RS_SYNC_LOG_ST CHECK (RESULT_STATUS IN ('SUCCESS','FAILED','EMPTY'))
  )]');

  --------------------------------------------------------------------------
  -- PART 3：存量表加列
  --   RS_FIELD_DEF：采集字段标记（定义锁 + 值只读的依据）
  --   RS_RECORD   ：幂等键 + 变更指纹 + 同步时间
  --------------------------------------------------------------------------
  add_col('RS_FIELD_DEF', 'SOURCE_TYPE',    q'[CHAR(1) DEFAULT '0' NOT NULL]');
  add_col('RS_FIELD_DEF', 'SYNC_CONFIG_ID', 'NUMBER(19)');

  add_col('RS_RECORD', 'EXTERNAL_ID',   'VARCHAR2(200)');
  add_col('RS_RECORD', 'EXTERNAL_HASH', 'VARCHAR2(64)');
  add_col('RS_RECORD', 'SYNC_TIME',     'DATE');

  --------------------------------------------------------------------------
  -- PART 4：索引
  --
  --  ★★ 幂等键必须用「函数索引」，不能直接用 (CATEGORY_ID, EXTERNAL_ID)：
  --     Oracle 只有在**索引的全部列**都为 NULL 时才不生成索引条目。
  --     人工录入记录的 EXTERNAL_ID 为 NULL 但 CATEGORY_ID 非空 ⇒ 仍会生成 (123, NULL) 条目
  --     ⇒ 同一成果类型下第二条人工记录即报 ORA-01452（实测踩中）。
  --     用 CASE 把「无外部主键」的行整体变为全 NULL 键，即可实现"仅对同步数据唯一"。
  --------------------------------------------------------------------------
  ddl_idx(q'[CREATE UNIQUE INDEX UQ_RS_REC_SYNC ON RS_RECORD (
      CASE WHEN EXTERNAL_ID IS NOT NULL THEN CATEGORY_ID END,
      CASE WHEN EXTERNAL_ID IS NOT NULL THEN EXTERNAL_ID END)]');

  -- 幂等定位/回查用的普通索引（MERGE 的 ON、IN 列表回查、差集模式左连接）
  ddl_idx(q'[CREATE INDEX IDX_RS_REC_SYNC ON RS_RECORD (CATEGORY_ID, EXTERNAL_ID)]');
  ddl_idx(q'[CREATE INDEX IDX_RS_SYNC_LOG_CAT ON RS_SYNC_LOG (CATEGORY_ID, RUN_TIME)]');
  ddl_idx(q'[CREATE INDEX IDX_RS_SYNC_MAP_CFG ON RS_SYNC_MAPPING (CONFIG_ID, SORT_NO)]');
END;
/

-- ===========================================================================
--  PART 5：注释（COMMENT ON 天然幂等）
-- ===========================================================================
COMMENT ON TABLE  RS_SYNC_CONFIG IS '成果类型级数据同步配置（源 SQL + 增量列 + 单次行数上限）';
COMMENT ON COLUMN RS_SYNC_CONFIG.CATEGORY_ID      IS '目标成果类型（一个类型最多一条配置）';
COMMENT ON COLUMN RS_SYNC_CONFIG.SOURCE_SQL       IS '源数据 SQL（仅允许单条 SELECT，由平台包装为内联视图）';
COMMENT ON COLUMN RS_SYNC_CONFIG.PK_EXPR          IS '源主键表达式（单列或多列拼接），用于生成 RS_RECORD.EXTERNAL_ID';
COMMENT ON COLUMN RS_SYNC_CONFIG.WATERMARK_COLUMN IS '增量列（必须是源结果集中的列名）；为空=全量差集模式，不推进游标';
COMMENT ON COLUMN RS_SYNC_CONFIG.LAST_WATERMARK   IS '上次成功批次的增量列最大值（事务提交后推进）';
COMMENT ON COLUMN RS_SYNC_CONFIG.LAST_EXTERNAL_ID IS '复合游标：同水位值下的续传位点，防止同值多行被漏采';
COMMENT ON COLUMN RS_SYNC_CONFIG.RECORD_STATUS    IS '采集记录入库状态：DRAFT（默认，需人工补全后发布）/ PUBLISHED';
COMMENT ON COLUMN RS_SYNC_CONFIG.MAX_ROWS         IS '单次同步最大行数，默认 500';
COMMENT ON COLUMN RS_SYNC_CONFIG.STATUS           IS 'ENABLED=启用在「成果维护」显示「执行同步」按钮';

COMMENT ON TABLE  RS_SYNC_MAPPING IS '源列 → 成果字段映射（IS_PK=1 的行只用于生成外部键，可不落字段）';
COMMENT ON COLUMN RS_SYNC_MAPPING.SOURCE_COLUMN IS '源结果集中的列名（保存时校验必须命中列解析结果）';
COMMENT ON COLUMN RS_SYNC_MAPPING.FIELD_KEY     IS '目标字段键（必须属于该类型且非 ATTACHMENT / 非多值类型）';
COMMENT ON COLUMN RS_SYNC_MAPPING.IS_PK         IS '1=参与生成 EXTERNAL_ID';
COMMENT ON COLUMN RS_SYNC_MAPPING.SEMANTIC_ROLE IS '冗余列语义：CODE→RESULT_CODE / NAME→RESULT_NAME / YEAR→YEAR_NO / OWNER→OWNER_USER / ORG→OWNER_ORG';

COMMENT ON TABLE  RS_SYNC_LOG IS '数据同步执行日志（每次点击「执行同步」一条）';
COMMENT ON COLUMN RS_SYNC_LOG.RESULT_STATUS IS 'SUCCESS=有写入 / EMPTY=本批已追平 / FAILED=整批回滚';

COMMENT ON COLUMN RS_FIELD_DEF.SOURCE_TYPE    IS '1=由数据同步维护（定义锁 + 值只读），0=平台自建（可编辑）';
COMMENT ON COLUMN RS_FIELD_DEF.SYNC_CONFIG_ID IS '所属同步配置；解绑映射后置空并恢复可编辑';
COMMENT ON COLUMN RS_RECORD.EXTERNAL_ID       IS '源侧主键（同步写入）；人工录入为 NULL';
COMMENT ON COLUMN RS_RECORD.EXTERNAL_HASH     IS '源行指纹 MD5；无变化则跳过更新';
COMMENT ON COLUMN RS_RECORD.SYNC_TIME         IS '最后一次被同步写入的时间';

-- ===========================================================================
--  PART 6：自检
-- ===========================================================================
PROMPT
PROMPT ============================================================
PROMPT  自检1：新表与列数（期望 3 张：CONFIG/MAPPING/LOG）
PROMPT ============================================================
SELECT t.TABLE_NAME,
       (SELECT COUNT(*) FROM USER_TAB_COLUMNS c WHERE c.TABLE_NAME = t.TABLE_NAME) AS COL_CNT
  FROM USER_TABLES t
 WHERE t.TABLE_NAME IN ('RS_SYNC_CONFIG','RS_SYNC_MAPPING','RS_SYNC_LOG')
 ORDER BY t.TABLE_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检2：存量表加列（期望 5 行：FIELD_DEF 2 + RECORD 3）
PROMPT ============================================================
SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE, DATA_LENGTH
  FROM USER_TAB_COLUMNS
 WHERE (TABLE_NAME = 'RS_FIELD_DEF' AND COLUMN_NAME IN ('SOURCE_TYPE','SYNC_CONFIG_ID'))
    OR (TABLE_NAME = 'RS_RECORD'   AND COLUMN_NAME IN ('EXTERNAL_ID','EXTERNAL_HASH','SYNC_TIME'))
 ORDER BY TABLE_NAME, COLUMN_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检3：索引（期望 3 行：UQ_RS_REC_SYNC 唯一 / IDX_RS_REC_SYNC 普通 / 日志索引）
PROMPT ============================================================
SELECT INDEX_NAME, TABLE_NAME, UNIQUENESS, STATUS
  FROM USER_INDEXES
 WHERE INDEX_NAME IN ('UQ_RS_REC_SYNC','IDX_RS_REC_SYNC','IDX_RS_SYNC_LOG_CAT','IDX_RS_SYNC_MAP_CFG')
 ORDER BY INDEX_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检4：序列（期望 3）
PROMPT ============================================================
SELECT SEQUENCE_NAME FROM USER_SEQUENCES
 WHERE SEQUENCE_NAME IN ('SEQ_RS_SYNC_CONFIG','SEQ_RS_SYNC_MAPPING','SEQ_RS_SYNC_LOG')
 ORDER BY SEQUENCE_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检5：异常检查（以下两条均期望 0）
PROMPT ============================================================
-- 5.1 期望 0：新表缺主键
SELECT COUNT(*) AS TABLES_WITHOUT_PK
  FROM USER_TABLES t
 WHERE t.TABLE_NAME IN ('RS_SYNC_CONFIG','RS_SYNC_MAPPING','RS_SYNC_LOG')
   AND NOT EXISTS (SELECT 1 FROM USER_CONSTRAINTS c
                    WHERE c.TABLE_NAME = t.TABLE_NAME AND c.CONSTRAINT_TYPE = 'P');

-- 5.2 期望 0：RS_RECORD 存在重复的 (CATEGORY_ID, EXTERNAL_ID) —— 建唯一索引前应已为 0
SELECT COUNT(*) AS DUP_EXTERNAL_ID
  FROM (SELECT CATEGORY_ID, EXTERNAL_ID
          FROM RS_RECORD
         WHERE EXTERNAL_ID IS NOT NULL
         GROUP BY CATEGORY_ID, EXTERNAL_ID
        HAVING COUNT(*) > 1);

EXIT
