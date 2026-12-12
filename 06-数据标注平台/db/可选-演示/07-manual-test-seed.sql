-- ============================================================================
--  07 手动测试专用种子数据（可重复执行）
--  目标：LCQD / XEPDB1
--
--  生成：
--    · [MT] 图像框选任务 TASK-MT-0001（3 个待领取任务包）
--    · [MT] RAG 评测集 EVAL-MT-0001（3 条用例）
--    · [MT] 反馈 3 条（OPEN / TRIAGED / FIXED）
--
--  不影响演示数据；清理见文件末尾。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 200
SET LINESIZE 300

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  PROCEDURE wipe(p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
  EXCEPTION WHEN OTHERS THEN NULL;
  END;
BEGIN
  -- 先子后父
  wipe('DELETE FROM AN_ANNOTATION WHERE TASK_ITEM_ID BETWEEN 910501 AND 910599');
  wipe('DELETE FROM AN_QC_RECORD WHERE TASK_ITEM_ID BETWEEN 910501 AND 910599');
  wipe('DELETE FROM AN_SETTLEMENT_ITEM WHERE TASK_ID = 910401');
  wipe('DELETE FROM AN_TASK_ITEM WHERE TASK_ID = 910401');
  wipe('DELETE FROM AN_TASK WHERE ID = 910401');
  wipe('DELETE FROM AN_EVAL_RESULT WHERE EVAL_SET_ID = 910701');
  wipe('DELETE FROM AN_EVAL_RUN WHERE EVAL_SET_ID = 910701');
  wipe('DELETE FROM AN_EVAL_CASE WHERE EVAL_SET_ID = 910701');
  wipe('DELETE FROM AN_EVAL_SET WHERE ID = 910701');
  wipe('DELETE FROM AN_FEEDBACK WHERE ID BETWEEN 910801 AND 910899');
  COMMIT;

  --------------------------------------------------------------------------
  -- 1) [MT] 图像框选任务（模板 900101 / 数据集 900201）
  --------------------------------------------------------------------------
  INSERT INTO AN_TASK (
    ID, TASK_CODE, TASK_NAME, TEMPLATE_ID, DATASET_ID, PUBLISHER_ID, PUBLISHER_NAME,
    DATA_TYPE, TASK_TYPE, DIFFICULTY, DESCRIPTION, REQUIREMENT,
    TOTAL_ITEMS, CLAIMED_ITEMS, DONE_ITEMS, PASSED_ITEMS,
    PRICE_PER_ITEM, POINT_PER_ITEM, TOTAL_BUDGET, QUOTA_PER_USER,
    CLAIM_MODE, START_TIME, DEADLINE, STATUS, PUBLISH_TIME, CREATE_BY, CREATE_TIME
  ) VALUES (
    910401, 'TASK-MT-0001', '[MT] 图像框选-手动测试', 900101, 900201, 'admin', '平台管理员',
    'IMAGE', 'BBOX', 'NORMAL', '用于手动测试的独立框选任务，包含 3 个待领取样本。',
    '每个目标一个框；遮挡超过 70% 不框；完成后提交质检。',
    3, 0, 0, 0, 0.50, 5, 1.50, 2,
    'CLAIM', SYSDATE, SYSDATE + 7, 'PUBLISHED', SYSDATE, 'admin', SYSDATE
  );

  INSERT INTO AN_TASK_ITEM (
    ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, STATUS,
    PRICE_AMOUNT, POINT_AMOUNT, CREATE_TIME
  )
  SELECT 910500 + ROWNUM, 910401, 900300 + ROWNUM, ROWNUM, 'PENDING',
         0.50, 5, SYSDATE
    FROM DUAL CONNECT BY ROWNUM <= 3;

  --------------------------------------------------------------------------
  -- 2) [MT] RAG 评测集
  --------------------------------------------------------------------------
  INSERT INTO AN_EVAL_SET (
    ID, RELEASE_ID, EVAL_CODE, EVAL_NAME, EVAL_TYPE, METRIC_JSON,
    STATUS, CREATE_BY, CREATE_TIME, REMARK
  ) VALUES (
    910701, NULL, 'EVAL-MT-0001', '[MT] RAG 回归评测', 'RAG',
    '{"metric":"recall@k","k":5,"threshold":0.8}',
    'PUBLISHED', 'admin', SYSDATE, '手动测试专用评测集'
  );

  INSERT INTO AN_EVAL_CASE (
    ID, EVAL_SET_ID, DATASET_ITEM_ID, QUESTION, GROUND_TRUTH, TAGS, DIFFICULTY, CREATE_TIME
  ) VALUES (
    910711, 910701, NULL, '外场试验申请需要哪些材料？',
    '试验大纲、风险评估、空域批复', '流程,外场', 'EASY', SYSDATE
  );
  INSERT INTO AN_EVAL_CASE (
    ID, EVAL_SET_ID, DATASET_ITEM_ID, QUESTION, GROUND_TRUTH, TAGS, DIFFICULTY, CREATE_TIME
  ) VALUES (
    910712, 910701, NULL, '缺陷框选的最小尺寸是多少？',
    '不小于 8×8 像素', '规范,框选', 'NORMAL', SYSDATE
  );
  INSERT INTO AN_EVAL_CASE (
    ID, EVAL_SET_ID, DATASET_ITEM_ID, QUESTION, GROUND_TRUTH, TAGS, DIFFICULTY, CREATE_TIME
  ) VALUES (
    910713, 910701, NULL, 'RAG 知识块如何处理跨页表格？',
    '按表头拆分并保留页码', 'RAG,表格', 'HARD', SYSDATE
  );

  --------------------------------------------------------------------------
  -- 3) [MT] 反馈
  --------------------------------------------------------------------------
  INSERT INTO AN_FEEDBACK (
    ID, RELEASE_ID, DATASET_ID, TASK_ITEM_ID, CASE_ID,
    SOURCE, TITLE, CONTENT, SEVERITY, STATUS, CREATE_BY, CREATE_TIME
  ) VALUES (
    910801, 3, 900201, NULL, NULL, 'MODEL',
    '[MT] 边界框偏移', '第 2 张图的车辆框整体向左偏移约 10%，需要复核。',
    'HIGH', 'OPEN', 'mt_tester', SYSDATE - 1
  );
  INSERT INTO AN_FEEDBACK (
    ID, RELEASE_ID, DATASET_ID, TASK_ITEM_ID, CASE_ID,
    SOURCE, TITLE, CONTENT, SEVERITY, STATUS, CREATE_BY, CREATE_TIME
  ) VALUES (
    910802, 2, NULL, NULL, NULL, 'RAG',
    '[MT] 知识块缺少页码', '跨页表格合并后丢失页码，无法回溯原文。',
    'NORMAL', 'TRIAGED', 'mt_tester', SYSDATE - 2
  );
  INSERT INTO AN_FEEDBACK (
    ID, RELEASE_ID, DATASET_ID, TASK_ITEM_ID, CASE_ID,
    SOURCE, TITLE, CONTENT, SEVERITY, STATUS, CREATE_BY, CREATE_TIME
  ) VALUES (
    910803, 1, 900201, NULL, NULL, 'USER',
    '[MT] 导出字段缺失', 'COCO 导出缺少 image 的 file_name 字段。',
    'LOW', 'FIXED', 'mt_tester', SYSDATE - 3
  );

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[mt-seed]: 手动测试数据就绪（task 910401 / eval 910701 / feedback 910801-803）');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[mt-seed]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  [MT] 任务
PROMPT ============================================================
SELECT ID, TASK_CODE, TASK_NAME, STATUS, TOTAL_ITEMS FROM AN_TASK WHERE ID = 910401;
SELECT ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, STATUS FROM AN_TASK_ITEM WHERE TASK_ID = 910401 ORDER BY ID;

PROMPT ============================================================
PROMPT  [MT] 评测集
PROMPT ============================================================
SELECT ID, EVAL_CODE, EVAL_NAME, EVAL_TYPE, STATUS FROM AN_EVAL_SET WHERE ID = 910701;
SELECT ID, QUESTION, DIFFICULTY FROM AN_EVAL_CASE WHERE EVAL_SET_ID = 910701 ORDER BY ID;

PROMPT ============================================================
PROMPT  [MT] 反馈
PROMPT ============================================================
SELECT ID, SOURCE, SEVERITY, STATUS, TITLE FROM AN_FEEDBACK WHERE ID BETWEEN 910801 AND 910899 ORDER BY ID;

-- 清理（需要时手动执行）：
-- DELETE FROM AN_ANNOTATION WHERE TASK_ITEM_ID BETWEEN 910501 AND 910599;
-- DELETE FROM AN_QC_RECORD WHERE TASK_ITEM_ID BETWEEN 910501 AND 910599;
-- DELETE FROM AN_SETTLEMENT_ITEM WHERE TASK_ID = 910401;
-- DELETE FROM AN_TASK_ITEM WHERE TASK_ID = 910401;
-- DELETE FROM AN_TASK WHERE ID = 910401;
-- DELETE FROM AN_EVAL_RESULT WHERE EVAL_SET_ID = 910701;
-- DELETE FROM AN_EVAL_RUN WHERE EVAL_SET_ID = 910701;
-- DELETE FROM AN_EVAL_CASE WHERE EVAL_SET_ID = 910701;
-- DELETE FROM AN_EVAL_SET WHERE ID = 910701;
-- DELETE FROM AN_FEEDBACK WHERE ID BETWEEN 910801 AND 910899;
-- COMMIT;
