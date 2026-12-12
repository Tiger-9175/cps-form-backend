-- ============================================================================
--  数据标注协作分发平台 · 05 评测执行建表脚本
--  目标库：Oracle 18c XE，PDB=XEPDB1，schema=LCQD
--
--  作用：记录一次评测运行（模型/版本）与逐用例结果，支撑通过率与维度报告。
--
--  执行：
--    docker cp 05-eval-run-ddl.sql oracletrae:/tmp/an05.sql
--    docker exec -e NLS_LANG=AMERICAN_AMERICA.AL32UTF8 oracletrae \
--      sqlplus -S -L LCQD/LCQD@//localhost:1521/XEPDB1 @/tmp/an05.sql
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
      IF SQLCODE IN (-955, -2260, -2261, -2264, -1408, -1430, -2443) THEN
        DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-eval-run]: 已存在，跳过 -> ' || SUBSTR(p_sql, 1, 60));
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
  ddl(q'[CREATE SEQUENCE SEQ_AN_EVAL_RUN    START WITH 1 INCREMENT BY 1 NOCACHE]');
  ddl(q'[CREATE SEQUENCE SEQ_AN_EVAL_RESULT START WITH 1 INCREMENT BY 1 NOCACHE]');

  ddl(q'[CREATE TABLE AN_EVAL_RUN (
    ID           NUMBER(19)    NOT NULL,
    EVAL_SET_ID  NUMBER(19)    NOT NULL,
    RUN_CODE     VARCHAR2(64)  NOT NULL,
    RUN_NAME     VARCHAR2(200),
    MODEL_NAME   VARCHAR2(200),
    TOTAL_CASES  NUMBER(10)    DEFAULT 0 NOT NULL,
    PASSED_CASES NUMBER(10)    DEFAULT 0 NOT NULL,
    PASS_RATE    NUMBER(6,2)   DEFAULT 0 NOT NULL,
    AVG_SCORE    NUMBER(6,2)   DEFAULT 0 NOT NULL,
    STATUS       VARCHAR2(20)  DEFAULT 'COMPLETED' NOT NULL,
    CREATE_BY    VARCHAR2(64),
    CREATE_TIME  DATE          DEFAULT SYSDATE,
    REMARK       VARCHAR2(500),
    CONSTRAINT PK_AN_EVAL_RUN    PRIMARY KEY (ID),
    CONSTRAINT UK_AN_EVAL_RUN    UNIQUE (RUN_CODE),
    CONSTRAINT FK_AN_RUN_SET     FOREIGN KEY (EVAL_SET_ID) REFERENCES AN_EVAL_SET (ID),
    CONSTRAINT CK_AN_RUN_ST      CHECK (STATUS IN ('DRAFT','COMPLETED'))
  )]');

  ddl(q'[CREATE TABLE AN_EVAL_RESULT (
    ID           NUMBER(19)    NOT NULL,
    RUN_ID       NUMBER(19)    NOT NULL,
    EVAL_SET_ID  NUMBER(19)    NOT NULL,
    CASE_ID      NUMBER(19)    NOT NULL,
    PASSED       CHAR(1)       DEFAULT '0' NOT NULL,
    SCORE        NUMBER(6,2),
    REMARK       VARCHAR2(1000),
    CREATE_TIME  DATE          DEFAULT SYSDATE,
    CONSTRAINT PK_AN_EVAL_RESULT PRIMARY KEY (ID),
    CONSTRAINT UK_AN_RESULT_CASE UNIQUE (RUN_ID, CASE_ID),
    CONSTRAINT FK_AN_RESULT_RUN  FOREIGN KEY (RUN_ID) REFERENCES AN_EVAL_RUN (ID),
    CONSTRAINT CK_AN_RESULT_PASS CHECK (PASSED IN ('0','1'))
  )]');

  ddl(q'[CREATE INDEX IDX_AN_RUN_SET    ON AN_EVAL_RUN (EVAL_SET_ID, CREATE_TIME)]');
  ddl(q'[CREATE INDEX IDX_AN_RESULT_RUN ON AN_EVAL_RESULT (RUN_ID)]');

  cmt('AN_EVAL_RUN', NULL, '评测运行：一次模型/版本在评测集上的执行记录');
  cmt('AN_EVAL_RUN', 'MODEL_NAME', '被评测的模型/版本/智能体名称');
  cmt('AN_EVAL_RUN', 'PASS_RATE', '通过率百分比（0-100）');
  cmt('AN_EVAL_RUN', 'AVG_SCORE', '平均分');
  cmt('AN_EVAL_RESULT', NULL, '逐用例评测结果');
  cmt('AN_EVAL_RESULT', 'PASSED', '1 通过 / 0 未通过');
  cmt('AN_EVAL_RESULT', 'SCORE', '该用例得分（可选）');

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-eval-run]: 评测执行 2 表 / 2 序列 就绪');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-eval-run]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  自检：评测执行对象
PROMPT ============================================================
SELECT TABLE_NAME FROM USER_TABLES
 WHERE TABLE_NAME IN ('AN_EVAL_RUN','AN_EVAL_RESULT') ORDER BY TABLE_NAME;
SELECT COUNT(*) AS TAB_CNT FROM USER_TABLES WHERE TABLE_NAME LIKE 'AN\_%' ESCAPE '\';
SELECT COUNT(*) AS SEQ_CNT FROM USER_SEQUENCES WHERE SEQUENCE_NAME LIKE 'SEQ\_AN\_%' ESCAPE '\';
