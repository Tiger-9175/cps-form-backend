-- ============================================================================
--  V1.4_001_result_sync_truncate.sql
--  数据同步「长文本截断」计数列
--
--  背景：RS_FIELD_VALUE.VALUE_TEXT 是 2000 **字节**（AL32UTF8 下中文约 666 字），
--        超长内容会被 SUBSTRB 静默截断。截断本身是对的（避免 ORA-12899），
--        但用户需要知道"这条数据被截过"。
--        本列记录每批次被截断的字段值数量，供界面提示。
--
--  执行身份：LCQD   幂等：可重复执行
-- ============================================================================
SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED

DECLARE
  v NUMBER;
BEGIN
  SELECT COUNT(*) INTO v FROM USER_TAB_COLUMNS
   WHERE TABLE_NAME = 'RS_SYNC_LOG' AND COLUMN_NAME = 'TRUNCATED_CNT';
  IF v = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE RS_SYNC_LOG ADD (TRUNCATED_CNT NUMBER(10) DEFAULT 0)';
    DBMS_OUTPUT.PUT_LINE('已加列: RS_SYNC_LOG.TRUNCATED_CNT');
  ELSE
    DBMS_OUTPUT.PUT_LINE('已存在，跳过: RS_SYNC_LOG.TRUNCATED_CNT');
  END IF;
END;
/

COMMENT ON COLUMN RS_SYNC_LOG.TRUNCATED_CNT IS '本批次被截断的字段值数量（VALUE_TEXT/SEARCH_TEXT 超过字节上限）';

PROMPT
PROMPT ============================================================
PROMPT  自检：新列（期望 1 行）
PROMPT ============================================================
SELECT COLUMN_NAME, DATA_TYPE, DATA_DEFAULT
  FROM USER_TAB_COLUMNS
 WHERE TABLE_NAME = 'RS_SYNC_LOG' AND COLUMN_NAME = 'TRUNCATED_CNT';

EXIT
