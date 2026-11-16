-- ============================================================
-- ChatBI P1-01 LLM 可运营：Prompt 版本
-- ============================================================
SET DEFINE OFF;

BEGIN
  EXECUTE IMMEDIATE 'ALTER TABLE LCQD.CHATBI_LLM_USAGE ADD (PROMPT_VERSION VARCHAR2(32))';
EXCEPTION WHEN OTHERS THEN
  IF SQLCODE != -01430 THEN -- column already exists
    RAISE;
  END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE 'COMMENT ON COLUMN LCQD.CHATBI_LLM_USAGE.PROMPT_VERSION IS ''Prompt 版本，便于回滚与对比''';
EXCEPTION WHEN OTHERS THEN NULL;
END;
/

COMMIT;
