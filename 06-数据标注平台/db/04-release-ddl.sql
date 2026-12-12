-- ============================================================================
--  数据标注协作分发平台 · 04 数据集发布与评测建表脚本
--  目标库：Oracle 18c XE，PDB=XEPDB1，schema=LCQD
--
--  作用：
--    1) 新增 6 张表：标注规范 / 数据集发布物 / 发布样本映射 / 评测集 / 评测用例 / 导出任务
--    2) 扩展 AN_TEMPLATE / AN_DATASET / AN_TASK 的题型、数据类型与业务字段
--    3) 为 A（质量检验视觉）、B（外场维修知识化）两个场景提供发布与评测底座
--
--  执行（在 01-ddl.sql 之后）：
--    docker cp 04-release-ddl.sql oracletrae:/tmp/an04.sql
--    docker exec -e NLS_LANG=AMERICAN_AMERICA.AL32UTF8 oracletrae \
--      sqlplus -S -L LCQD/LCQD@//localhost:1521/XEPDB1 @/tmp/an04.sql
--
--  幂等：已存在对象静默跳过；重复执行不会破坏既有数据。
--  约定：布尔 CHAR(1)('1'/'0')；时间 DATE；主键 NUMBER(19) 由序列生成。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 200
SET LINESIZE 300

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  PROCEDURE ddl(p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
  EXCEPTION
    WHEN OTHERS THEN
      -- -955 名称已用 / -2260 主键冲突 / -2261 唯一约束重复 / -2264 约束名已用
      -- -1408 索引列重复 / -1430 列已存在 / -2443 约束不存在
      IF SQLCODE IN (-955, -2260, -2261, -2264, -1408, -1430, -2443) THEN
        DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-release]: 已存在，跳过 -> ' || SUBSTR(p_sql, 1, 60));
      ELSE
        RAISE;
      END IF;
  END;

  PROCEDURE cmt(p_tab VARCHAR2, p_col VARCHAR2, p_text VARCHAR2) IS
  BEGIN
    IF p_col IS NULL THEN
      EXECUTE IMMEDIATE 'COMMENT ON TABLE ' || p_tab || ' IS ''' || REPLACE(p_text, '''', '''''') || '''';
    ELSE
      EXECUTE IMMEDIATE 'COMMENT ON COLUMN ' || p_tab || '.' || p_col || ' IS ''' || REPLACE(p_text, '''', '''''') || '''';
    END IF;
  END;
BEGIN
  --------------------------------------------------------------------------
  -- 0. 序列
  --------------------------------------------------------------------------
  ddl(q'[CREATE SEQUENCE SEQ_AN_GUIDELINE      START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_AN_RELEASE        START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_AN_RELEASE_ITEM   START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_AN_EVAL_SET       START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_AN_EVAL_CASE      START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_AN_EXPORT_JOB     START WITH 1 INCREMENT BY 1 NOCACHE]');

  --------------------------------------------------------------------------
  -- 1. 标注规范：版本化，绑定模板
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE AN_GUIDELINE (
    ID             NUMBER(19)     NOT NULL,
    TEMPLATE_ID    NUMBER(19)     NOT NULL,
    VERSION        VARCHAR2(20)   NOT NULL,
    TITLE          VARCHAR2(200)  NOT NULL,
    CONTENT        CLOB,
    EXAMPLES_JSON  CLOB,
    STATUS         VARCHAR2(20)   DEFAULT 'DRAFT' NOT NULL,
    EFFECTIVE_TIME DATE,
    CREATE_BY      VARCHAR2(64),
    CREATE_TIME    DATE           DEFAULT SYSDATE,
    UPDATE_BY      VARCHAR2(64),
    UPDATE_TIME    DATE,
    REMARK         VARCHAR2(500),
    CONSTRAINT PK_AN_GUIDELINE     PRIMARY KEY (ID),
    CONSTRAINT UK_AN_GUIDE_VER     UNIQUE (TEMPLATE_ID, VERSION),
    CONSTRAINT CK_AN_GUIDE_ST      CHECK (STATUS IN ('DRAFT','PUBLISHED','OFFLINE'))
  )]');

  --------------------------------------------------------------------------
  -- 2. 数据集发布物：训练 / 知识库 / 评测的统一出口
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE AN_DATASET_RELEASE (
    ID               NUMBER(19)     NOT NULL,
    RELEASE_CODE     VARCHAR2(64)   NOT NULL,
    DATASET_ID       NUMBER(19)     NOT NULL,
    DATASET_VERSION  NUMBER(10)     DEFAULT 1 NOT NULL,
    RELEASE_TYPE     VARCHAR2(20)   NOT NULL,
    RELEASE_NAME     VARCHAR2(200)  NOT NULL,
    TEMPLATE_ID      NUMBER(19),
    GUIDELINE_ID     NUMBER(19),
    SCHEMA_SNAPSHOT  CLOB,
    LABEL_MAP        CLOB,
    ITEM_COUNT       NUMBER(19)     DEFAULT 0 NOT NULL,
    SPLIT_JSON       CLOB,
    STATS_JSON       CLOB,
    QUALITY_REPORT   CLOB,
    MANIFEST_JSON    CLOB,
    STATUS           VARCHAR2(20)   DEFAULT 'DRAFT' NOT NULL,
    RELEASED_BY      VARCHAR2(64),
    RELEASED_TIME    DATE,
    CREATE_BY        VARCHAR2(64),
    CREATE_TIME      DATE           DEFAULT SYSDATE,
    UPDATE_BY        VARCHAR2(64),
    UPDATE_TIME      DATE,
    REMARK           VARCHAR2(500),
    CONSTRAINT PK_AN_RELEASE       PRIMARY KEY (ID),
    CONSTRAINT UK_AN_RELEASE_CODE  UNIQUE (RELEASE_CODE),
    CONSTRAINT CK_AN_RELEASE_TYPE  CHECK (RELEASE_TYPE IN ('TRAINING','KNOWLEDGE','EVAL')),
    CONSTRAINT CK_AN_RELEASE_ST    CHECK (STATUS IN ('DRAFT','BUILT','RELEASED','DEPRECATED'))
  )]');

  --------------------------------------------------------------------------
  -- 3. 发布物与样本映射：split + hash，保证可复现
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE AN_RELEASE_ITEM (
    ID              NUMBER(19)    NOT NULL,
    RELEASE_ID      NUMBER(19)    NOT NULL,
    DATASET_ITEM_ID NUMBER(19)    NOT NULL,
    SPLIT           VARCHAR2(10),
    CONTENT_HASH    VARCHAR2(64),
    CREATE_TIME     DATE          DEFAULT SYSDATE,
    CONSTRAINT PK_AN_RELEASE_ITEM  PRIMARY KEY (ID),
    CONSTRAINT UK_AN_REL_ITEM      UNIQUE (RELEASE_ID, DATASET_ITEM_ID),
    CONSTRAINT FK_AN_REL_RELEASE   FOREIGN KEY (RELEASE_ID) REFERENCES AN_DATASET_RELEASE (ID),
    CONSTRAINT CK_AN_REL_SPLIT     CHECK (SPLIT IS NULL OR SPLIT IN ('TRAIN','VAL','TEST'))
  )]');

  --------------------------------------------------------------------------
  -- 4. 评测集与评测用例
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE AN_EVAL_SET (
    ID          NUMBER(19)     NOT NULL,
    RELEASE_ID  NUMBER(19),
    EVAL_CODE   VARCHAR2(64)   NOT NULL,
    EVAL_NAME   VARCHAR2(200)  NOT NULL,
    EVAL_TYPE   VARCHAR2(20)   NOT NULL,
    METRIC_JSON CLOB,
    STATUS      VARCHAR2(20)   DEFAULT 'DRAFT' NOT NULL,
    CREATE_BY   VARCHAR2(64),
    CREATE_TIME DATE           DEFAULT SYSDATE,
    REMARK      VARCHAR2(500),
    CONSTRAINT PK_AN_EVAL_SET   PRIMARY KEY (ID),
    CONSTRAINT UK_AN_EVAL_CODE  UNIQUE (EVAL_CODE),
    CONSTRAINT CK_AN_EVAL_TYPE  CHECK (EVAL_TYPE IN ('CV','RAG','SFT')),
    CONSTRAINT CK_AN_EVAL_ST    CHECK (STATUS IN ('DRAFT','PUBLISHED','OFFLINE'))
  )]');

  ddl(q'[CREATE TABLE AN_EVAL_CASE (
    ID              NUMBER(19)    NOT NULL,
    EVAL_SET_ID     NUMBER(19)    NOT NULL,
    DATASET_ITEM_ID NUMBER(19),
    QUESTION        CLOB,
    GROUND_TRUTH    CLOB,
    TAGS            VARCHAR2(500),
    DIFFICULTY      VARCHAR2(20),
    CREATE_TIME     DATE          DEFAULT SYSDATE,
    CONSTRAINT PK_AN_EVAL_CASE    PRIMARY KEY (ID),
    CONSTRAINT FK_AN_CASE_SET     FOREIGN KEY (EVAL_SET_ID) REFERENCES AN_EVAL_SET (ID),
    CONSTRAINT CK_AN_CASE_DIFF    CHECK (DIFFICULTY IS NULL OR DIFFICULTY IN ('EASY','NORMAL','HARD'))
  )]');

  --------------------------------------------------------------------------
  -- 5. 导出任务：大文件异步、可追溯
  --------------------------------------------------------------------------
  ddl(q'[CREATE TABLE AN_EXPORT_JOB (
    ID          NUMBER(19)     NOT NULL,
    RELEASE_ID  NUMBER(19)     NOT NULL,
    FORMAT      VARCHAR2(20)   NOT NULL,
    FILE_PATH   VARCHAR2(1000),
    FILE_SIZE   NUMBER(19),
    CHECKSUM    VARCHAR2(64),
    STATUS      VARCHAR2(20)   DEFAULT 'PENDING' NOT NULL,
    MESSAGE     VARCHAR2(1000),
    CREATE_BY   VARCHAR2(64),
    CREATE_TIME DATE           DEFAULT SYSDATE,
    FINISH_TIME DATE,
    CONSTRAINT PK_AN_EXPORT_JOB   PRIMARY KEY (ID),
    CONSTRAINT FK_AN_EXPORT_REL   FOREIGN KEY (RELEASE_ID) REFERENCES AN_DATASET_RELEASE (ID),
    CONSTRAINT CK_AN_EXPORT_FMT   CHECK (FORMAT IN ('MANIFEST','JSONL','RAG','QA','COCO','YOLO','SFT','CSV')),
    CONSTRAINT CK_AN_EXPORT_ST    CHECK (STATUS IN ('PENDING','RUNNING','DONE','FAILED'))
  )]');

  --------------------------------------------------------------------------
  -- 6. 既有表扩展：数据类型 / 题型 / 业务上下文
  --------------------------------------------------------------------------
  ddl(q'[ALTER TABLE AN_TEMPLATE DROP CONSTRAINT CK_AN_TEMPLATE_TT]');
  ddl(q'[ALTER TABLE AN_TEMPLATE ADD CONSTRAINT CK_AN_TEMPLATE_TT
          CHECK (TASK_TYPE IN ('BBOX','CLS','NER','TRANSCRIPT','FRAME_TAG','SEG','FORM','QA','RELEVANCE'))]');

  ddl(q'[ALTER TABLE AN_TEMPLATE DROP CONSTRAINT CK_AN_TEMPLATE_DT]');
  ddl(q'[ALTER TABLE AN_TEMPLATE ADD CONSTRAINT CK_AN_TEMPLATE_DT
          CHECK (DATA_TYPE IN ('IMAGE','TEXT','AUDIO','VIDEO','DOC'))]');

  ddl(q'[ALTER TABLE AN_DATASET DROP CONSTRAINT CK_AN_DATASET_DT]');
  ddl(q'[ALTER TABLE AN_DATASET ADD CONSTRAINT CK_AN_DATASET_DT
          CHECK (DATA_TYPE IN ('IMAGE','TEXT','AUDIO','VIDEO','DOC'))]');

  ddl(q'[ALTER TABLE AN_TASK DROP CONSTRAINT CK_AN_TASK_DT]');
  ddl(q'[ALTER TABLE AN_TASK ADD CONSTRAINT CK_AN_TASK_DT
          CHECK (DATA_TYPE IN ('IMAGE','TEXT','AUDIO','VIDEO','DOC'))]');

  ddl(q'[ALTER TABLE AN_DATASET ADD (DATASET_TYPE VARCHAR2(20) DEFAULT 'TRAINING' NOT NULL)]');
  ddl(q'[ALTER TABLE AN_DATASET ADD (BIZ_TYPE VARCHAR2(30))]');
  ddl(q'[ALTER TABLE AN_DATASET ADD (BIZ_REF VARCHAR2(100))]');
  ddl(q'[ALTER TABLE AN_DATASET ADD (VERSION_NO NUMBER(10) DEFAULT 1 NOT NULL)]');

  ddl(q'[ALTER TABLE AN_TASK ADD (DATASET_VERSION NUMBER(10))]');
  ddl(q'[ALTER TABLE AN_TASK ADD (RELEASE_TARGET_ID NUMBER(19))]');
  ddl(q'[ALTER TABLE AN_TASK ADD (BIZ_TYPE VARCHAR2(30))]');
  ddl(q'[ALTER TABLE AN_TASK ADD (BIZ_REF VARCHAR2(100))]');

  ddl(q'[ALTER TABLE AN_DATASET ADD CONSTRAINT CK_AN_DATASET_TYPE
          CHECK (DATASET_TYPE IN ('TRAINING','KNOWLEDGE','EVAL','MIXED'))]');

  --------------------------------------------------------------------------
  -- 7. 索引
  --------------------------------------------------------------------------
  ddl(q'[CREATE INDEX IDX_AN_REL_DATASET  ON AN_DATASET_RELEASE (DATASET_ID, STATUS)]');
  ddl(q'[CREATE INDEX IDX_AN_REL_TYPE     ON AN_DATASET_RELEASE (RELEASE_TYPE, STATUS)]');
  ddl(q'[CREATE INDEX IDX_AN_REL_ITEM     ON AN_RELEASE_ITEM (RELEASE_ID)]');
  ddl(q'[CREATE INDEX IDX_AN_EVAL_CASE    ON AN_EVAL_CASE (EVAL_SET_ID)]');
  ddl(q'[CREATE INDEX IDX_AN_EXPORT_REL   ON AN_EXPORT_JOB (RELEASE_ID, STATUS)]');
  ddl(q'[CREATE INDEX IDX_AN_TASK_RELEASE ON AN_TASK (RELEASE_TARGET_ID)]');

  --------------------------------------------------------------------------
  -- 8. 注释
  --------------------------------------------------------------------------
  cmt('AN_GUIDELINE', NULL, '标注规范：版本化正文与示例，绑定模板');
  cmt('AN_GUIDELINE', 'TEMPLATE_ID', '所属模板');
  cmt('AN_GUIDELINE', 'VERSION', '规范版本，与模板版本解耦');
  cmt('AN_GUIDELINE', 'CONTENT', 'Markdown 正文：口径、步骤、边界案例');
  cmt('AN_GUIDELINE', 'EXAMPLES_JSON', '示例样本与判定说明');
  cmt('AN_GUIDELINE', 'STATUS', 'DRAFT/PUBLISHED/OFFLINE');

  cmt('AN_DATASET_RELEASE', NULL, '数据集发布物：训练集/知识库/评测集的统一出口');
  cmt('AN_DATASET_RELEASE', 'RELEASE_TYPE', 'TRAINING 训练 / KNOWLEDGE 知识库 / EVAL 评测');
  cmt('AN_DATASET_RELEASE', 'DATASET_VERSION', '数据集版本，发布后冻结');
  cmt('AN_DATASET_RELEASE', 'SCHEMA_SNAPSHOT', '发布时的模板 Schema 快照');
  cmt('AN_DATASET_RELEASE', 'LABEL_MAP', '平台标签到模型类别的映射');
  cmt('AN_DATASET_RELEASE', 'SPLIT_JSON', 'train/val/test 数量与比例');
  cmt('AN_DATASET_RELEASE', 'STATS_JSON', '类别分布、重复率、缺失率等统计');
  cmt('AN_DATASET_RELEASE', 'QUALITY_REPORT', '数据集级质量报告');
  cmt('AN_DATASET_RELEASE', 'MANIFEST_JSON', '文件清单、checksum、导出格式');
  cmt('AN_DATASET_RELEASE', 'STATUS', 'DRAFT/BUILT/RELEASED/DEPRECATED');

  cmt('AN_RELEASE_ITEM', NULL, '发布物与样本映射：保证版本可复现');
  cmt('AN_RELEASE_ITEM', 'SPLIT', 'TRAIN/VAL/TEST');
  cmt('AN_RELEASE_ITEM', 'CONTENT_HASH', '样本内容 hash，用于去重与校验');

  cmt('AN_EVAL_SET', NULL, '评测集：CV/RAG/SFT 指标基线');
  cmt('AN_EVAL_SET', 'EVAL_TYPE', 'CV/RAG/SFT');
  cmt('AN_EVAL_SET', 'METRIC_JSON', '指标配置与阈值');

  cmt('AN_EVAL_CASE', NULL, '评测用例：问题、标准答案、标签与难度');
  cmt('AN_EVAL_CASE', 'GROUND_TRUTH', '标准答案或标准标注');

  cmt('AN_EXPORT_JOB', NULL, '导出任务：格式、文件、checksum、状态');
  cmt('AN_EXPORT_JOB', 'FORMAT', 'MANIFEST/JSONL/RAG/QA/COCO/YOLO/SFT/CSV');
  cmt('AN_EXPORT_JOB', 'CHECKSUM', '导出文件 SHA-256');

  cmt('AN_DATASET', 'DATASET_TYPE', 'TRAINING/KNOWLEDGE/EVAL/MIXED');
  cmt('AN_DATASET', 'BIZ_TYPE', '业务类型：QUALITY/DOC/MAINT/OTHER');
  cmt('AN_DATASET', 'BIZ_REF', '业务引用：型号/项目/批次');
  cmt('AN_DATASET', 'VERSION_NO', '数据集版本号');
  cmt('AN_TASK', 'DATASET_VERSION', '任务锁定的数据集版本');
  cmt('AN_TASK', 'RELEASE_TARGET_ID', '任务产出目标发布物');
  cmt('AN_TASK', 'BIZ_TYPE', '业务类型');
  cmt('AN_TASK', 'BIZ_REF', '业务引用');

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-release]: 发布与评测底座 6 表 / 6 序列 就绪');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-release]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  自检：表与序列清单（期望 19 / 19）
PROMPT ============================================================
SELECT COUNT(*) AS TAB_CNT FROM USER_TABLES WHERE TABLE_NAME LIKE 'AN\_%' ESCAPE '\';
SELECT COUNT(*) AS SEQ_CNT FROM USER_SEQUENCES WHERE SEQUENCE_NAME LIKE 'SEQ\_AN\_%' ESCAPE '\';

PROMPT ============================================================
PROMPT  自检：发布底座对象
PROMPT ============================================================
SELECT TABLE_NAME FROM USER_TABLES
 WHERE TABLE_NAME IN ('AN_GUIDELINE','AN_DATASET_RELEASE','AN_RELEASE_ITEM',
                      'AN_EVAL_SET','AN_EVAL_CASE','AN_EXPORT_JOB')
 ORDER BY TABLE_NAME;
