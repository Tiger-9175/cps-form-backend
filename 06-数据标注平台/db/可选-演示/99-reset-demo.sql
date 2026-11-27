-- ============================================================================
--  99-reset-demo.sql  【仅限开发/演示环境，禁止在生产执行】
--
--  清空本平台 13 张业务表并重置自增序列，用于把演示环境恢复到初始状态。
--  执行后需紧接着执行 02-seed.sql：
--    sqlplus LCQD/LCQD@//localhost:1521/XEPDB1 @99-reset-demo.sql
--    sqlplus LCQD/LCQD@//localhost:1521/XEPDB1 @02-seed.sql
-- ============================================================================
SET DEFINE OFF
SET SERVEROUTPUT ON
ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  PROCEDURE run(p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
  END;
BEGIN
  -- 按外键依赖从子到父清空
  run('DELETE FROM AN_SETTLEMENT_ITEM');
  run('DELETE FROM AN_SETTLEMENT');
  run('DELETE FROM AN_ANNOTATION');
  run('DELETE FROM AN_QC_RECORD');
  run('DELETE FROM AN_POINT_LOG');
  run('DELETE FROM AN_POINT_ACCOUNT');
  run('DELETE FROM AN_MEMBER');
  run('DELETE FROM AN_TASK_ITEM');
  run('DELETE FROM AN_TASK');
  run('DELETE FROM AN_DATASET_ITEM');
  run('DELETE FROM AN_DATASET');
  run('DELETE FROM AN_TEMPLATE');
  run('DELETE FROM AN_OPERATION_LOG');

  -- 重置序列（Oracle 12c+）
  FOR s IN (SELECT SEQUENCE_NAME FROM USER_SEQUENCES WHERE SEQUENCE_NAME LIKE 'SEQ\_AN\_%' ESCAPE '\') LOOP
    BEGIN
      EXECUTE IMMEDIATE 'ALTER SEQUENCE ' || s.SEQUENCE_NAME || ' RESTART START WITH 1';
    EXCEPTION WHEN OTHERS THEN
      DBMS_OUTPUT.PUT_LINE('序列重置跳过: ' || s.SEQUENCE_NAME || ' -> ' || SQLERRM);
    END;
  END LOOP;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-reset]: 演示数据已清空，请执行 02-seed.sql 重新灌入');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-reset]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/
