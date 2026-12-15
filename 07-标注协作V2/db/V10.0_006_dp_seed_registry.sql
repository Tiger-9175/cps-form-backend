-- ============================================================================
--  数据标注平台 V2 · 默认种子（LCQD schema）
--  只建一个 BBOX 标签集/模板/规范，便于 B2 直接联调。
--  幂等：按编码判重，不重复插入。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  v_label_set_id NUMBER(19);
  v_template_id  NUMBER(19);
  v_cnt          NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM DP_LABEL_SET WHERE LABEL_SET_CODE = 'DP-DEFAULT-BBOX';
  IF v_cnt = 0 THEN
    v_label_set_id := SEQ_DP_ID.NEXTVAL;
    INSERT INTO DP_LABEL_SET (
      ID, LABEL_SET_CODE, LABEL_SET_NAME, DATA_TYPE, VERSION_NO, STATUS, CREATE_BY, REMARK
    ) VALUES (
      v_label_set_id, 'DP-DEFAULT-BBOX', '默认目标框选标签集', 'IMAGE', 1, 'PUBLISHED', 'system', 'B1 脚手架种子'
    );
    INSERT INTO DP_LABEL (ID, LABEL_SET_ID, LABEL_KEY, LABEL_NAME, COLOR, SORT_NO)
      VALUES (SEQ_DP_ID.NEXTVAL, v_label_set_id, 'defect', '缺陷', '#dc2626', 10);
    INSERT INTO DP_LABEL (ID, LABEL_SET_ID, LABEL_KEY, LABEL_NAME, COLOR, SORT_NO)
      VALUES (SEQ_DP_ID.NEXTVAL, v_label_set_id, 'normal', '正常', '#0b6b5d', 20);
  ELSE
    SELECT ID INTO v_label_set_id FROM DP_LABEL_SET WHERE LABEL_SET_CODE = 'DP-DEFAULT-BBOX';
  END IF;

  SELECT COUNT(*) INTO v_cnt FROM DP_TEMPLATE WHERE TEMPLATE_CODE = 'DP-DEFAULT-BBOX';
  IF v_cnt = 0 THEN
    v_template_id := SEQ_DP_ID.NEXTVAL;
    INSERT INTO DP_TEMPLATE (
      ID, TEMPLATE_CODE, TEMPLATE_NAME, DATA_TYPE, TASK_TYPE, LABEL_SET_ID,
      SCHEMA_JSON, VERSION_NO, STATUS, DESCRIPTION, CREATE_BY
    ) VALUES (
      v_template_id, 'DP-DEFAULT-BBOX', '默认目标框选模板', 'IMAGE', 'BBOX', v_label_set_id,
      q'~{"labels":[{"key":"defect","name":"缺陷","color":"#dc2626"},{"key":"normal","name":"正常","color":"#0b6b5d"}],"rules":{"multi":true}}~',
      1, 'PUBLISHED', 'B1 脚手架默认模板', 'system'
    );
    INSERT INTO DP_GUIDELINE (
      ID, TEMPLATE_ID, VERSION_NO, TITLE, CONTENT, STATUS, CREATE_BY
    ) VALUES (
      SEQ_DP_ID.NEXTVAL, v_template_id, 'v1.0', '默认框选规范',
      '框选完整目标，遮挡目标标记可见部分；边界案例由业务方补充。',
      'PUBLISHED', 'system'
    );
  END IF;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[dp-seed]: 默认标签集/模板/规范就绪');
END;
/

PROMPT ============================================================
PROMPT  种子自检
PROMPT ============================================================
SELECT LABEL_SET_CODE, LABEL_SET_NAME, STATUS FROM DP_LABEL_SET;
SELECT TEMPLATE_CODE, TEMPLATE_NAME, TASK_TYPE, STATUS FROM DP_TEMPLATE;
