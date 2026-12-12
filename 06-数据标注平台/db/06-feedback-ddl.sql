-- ============================================================================
--  数据标注协作分发平台 · 06 反馈闭环建表脚本
--  目标库：Oracle 18c XE，PDB=XEPDB1，schema=LCQD
--
--  作用：记录模型/RAG/用户对发布物的 badcase 反馈，并支持分诊状态流转。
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
        DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-feedback]: 已存在，跳过 -> ' || SUBSTR(p_sql, 1, 60));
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
  ddl(q'[CREATE SEQUENCE SEQ_AN_FEEDBACK START WITH 1 INCREMENT BY 1 NOCACHE]');

  ddl(q'[CREATE TABLE AN_FEEDBACK (
    ID           NUMBER(19)    NOT NULL,
    RELEASE_ID   NUMBER(19),
    DATASET_ID   NUMBER(19),
    TASK_ITEM_ID NUMBER(19),
    CASE_ID      NUMBER(19),
    SOURCE       VARCHAR2(20)  DEFAULT 'USER' NOT NULL,
    TITLE        VARCHAR2(200) NOT NULL,
    CONTENT      CLOB,
    SEVERITY     VARCHAR2(20)  DEFAULT 'NORMAL' NOT NULL,
    STATUS       VARCHAR2(20)  DEFAULT 'OPEN' NOT NULL,
    CREATE_BY    VARCHAR2(64),
    CREATE_TIME  DATE          DEFAULT SYSDATE,
    UPDATE_BY    VARCHAR2(64),
    UPDATE_TIME  DATE,
    CONSTRAINT PK_AN_FEEDBACK   PRIMARY KEY (ID),
    CONSTRAINT CK_AN_FB_SOURCE  CHECK (SOURCE IN ('MODEL','RAG','USER')),
    CONSTRAINT CK_AN_FB_SEV     CHECK (SEVERITY IN ('LOW','NORMAL','HIGH')),
    CONSTRAINT CK_AN_FB_ST      CHECK (STATUS IN ('OPEN','TRIAGED','FIXED','CLOSED'))
  )]');

  ddl(q'[CREATE INDEX IDX_AN_FB_STATUS ON AN_FEEDBACK (STATUS, CREATE_TIME)]');
  ddl(q'[CREATE INDEX IDX_AN_FB_RELEASE ON AN_FEEDBACK (RELEASE_ID)]');

  -- 反馈转补标任务后回写任务 ID
  ddl(q'[ALTER TABLE AN_FEEDBACK ADD (LINKED_TASK_ID NUMBER(19))]');
  cmt('AN_FEEDBACK', 'LINKED_TASK_ID', '由反馈转成的补标任务 ID');

  cmt('AN_FEEDBACK', NULL, '发布物/样本反馈：模型/RAG/用户 badcase');
  cmt('AN_FEEDBACK', 'SOURCE', 'MODEL 模型 / RAG 问答 / USER 用户');
  cmt('AN_FEEDBACK', 'SEVERITY', 'LOW/NORMAL/HIGH');
  cmt('AN_FEEDBACK', 'STATUS', 'OPEN 待受理 / TRIAGED 已受理 / FIXED 已修复 / CLOSED 已关闭');

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-feedback]: 反馈 1 表 / 1 序列 就绪');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-feedback]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  自检：反馈对象
PROMPT ============================================================
SELECT TABLE_NAME FROM USER_TABLES WHERE TABLE_NAME = 'AN_FEEDBACK';
SELECT COUNT(*) AS TAB_CNT FROM USER_TABLES WHERE TABLE_NAME LIKE 'AN\_%' ESCAPE '\';
SELECT COUNT(*) AS SEQ_CNT FROM USER_SEQUENCES WHERE SEQUENCE_NAME LIKE 'SEQ\_AN\_%' ESCAPE '\';
