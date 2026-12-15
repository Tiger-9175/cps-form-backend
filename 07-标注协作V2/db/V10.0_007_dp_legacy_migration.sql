-- ============================================================================
--  数据标注平台 V2 · B5 存量资产迁移（LCQD schema）
--  文件：V10.0_007_dp_legacy_migration.sql
--  作用：
--    1) AN_DATASET  -> DP_DATASET（LEGACY_ID 幂等）
--    2) AN_DATASET_ITEM -> DP_ITEM + DP_ITEM_VERSION + 冻结版本 v1 + 版本条目
--    3) AN_TEMPLATE -> DP_TEMPLATE（按 TEMPLATE_CODE 幂等）
--    4) AN_GUIDELINE -> DP_GUIDELINE（按 TEMPLATE_ID + VERSION_NO 幂等）
--  不迁移：AN_TASK / AN_TASK_ITEM / AN_ANNOTATION 等过程数据，保留在 AN_* 只读归档
--  幂等：重复执行不产生重复数据；已迁移数据集按 LEGACY_ID 跳过
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  v_ds_id    NUMBER(19);
  v_ver_id   NUMBER(19);
  v_item_id  NUMBER(19);
  v_iv_id    NUMBER(19);
  v_tpl_id   NUMBER(19);
  v_code     VARCHAR2(64);
  v_cnt      NUMBER;
  v_ds_cnt   NUMBER := 0;
  v_item_cnt NUMBER := 0;
  v_tpl_cnt  NUMBER := 0;
  v_gd_cnt   NUMBER := 0;
BEGIN
  -- ---------------- 数据集 / 样本 ----------------
  FOR a IN (SELECT * FROM AN_DATASET d
             WHERE NOT EXISTS (SELECT 1 FROM DP_DATASET p WHERE p.LEGACY_ID = d.ID)
             ORDER BY d.ID) LOOP
    v_code := a.DATASET_CODE;
    SELECT COUNT(*) INTO v_cnt FROM DP_DATASET WHERE DATASET_CODE = v_code;
    IF v_cnt > 0 THEN
      v_code := 'AN-' || a.ID;
    END IF;

    v_ds_id  := SEQ_DP_ID.NEXTVAL;
    v_ver_id := SEQ_DP_ID.NEXTVAL;

    INSERT INTO DP_DATASET (
      ID, DATASET_CODE, DATASET_NAME, DATA_TYPE, DESCRIPTION,
      OWNER_ID, OWNER_NAME, CURRENT_VERSION_ID, STATUS, LEGACY_ID,
      CREATE_BY, CREATE_TIME
    ) VALUES (
      v_ds_id, v_code, a.DATASET_NAME, a.DATA_TYPE, a.DESCRIPTION,
      a.OWNER_ID, a.OWNER_NAME, NULL, 'ENABLED', a.ID,
      a.CREATE_BY, NVL(a.CREATE_TIME, SYSDATE)
    );

    INSERT INTO DP_DATASET_VERSION (
      ID, DATASET_ID, VERSION_NO, VERSION_NAME, STATUS, ITEM_COUNT,
      CREATE_BY, CREATE_TIME, FROZEN_BY, FROZEN_TIME, REMARK
    ) VALUES (
      v_ver_id, v_ds_id, 1, 'legacy-v1', 'FROZEN', 0,
      a.CREATE_BY, NVL(a.CREATE_TIME, SYSDATE), 'migration', SYSDATE, 'B5 存量迁移：旧样本全量冻结为 v1'
    );

    v_cnt := 0;
    FOR i IN (SELECT * FROM AN_DATASET_ITEM x
               WHERE x.DATASET_ID = a.ID
               ORDER BY x.ITEM_NO, x.ID) LOOP
      v_item_id := SEQ_DP_ID.NEXTVAL;
      v_iv_id   := SEQ_DP_ID.NEXTVAL;
      v_cnt     := v_cnt + 1;

      INSERT INTO DP_ITEM (
        ID, DATASET_ID, ITEM_KEY, DATA_TYPE, CURRENT_VERSION_ID, STATUS,
        LEGACY_ID, CREATE_BY, CREATE_TIME
      ) VALUES (
        v_item_id, v_ds_id,
        NVL(i.ITEM_KEY, 'LEGACY-' || i.ID), a.DATA_TYPE, v_iv_id, 'ACTIVE',
        i.ID, a.CREATE_BY, NVL(i.CREATE_TIME, SYSDATE)
      );

      INSERT INTO DP_ITEM_VERSION (
        ID, ITEM_ID, VERSION_NO, CONTENT, FILE_NAME, FILE_PATH, FILE_URL,
        MIME_TYPE, FILE_SIZE, WIDTH, HEIGHT, DURATION_MS, META_JSON,
        CONTENT_HASH, CREATE_BY, CREATE_TIME
      ) VALUES (
        v_iv_id, v_item_id, 1, i.CONTENT, i.FILE_NAME, i.FILE_PATH, i.FILE_URL,
        i.MIME_TYPE, i.FILE_SIZE, i.WIDTH, i.HEIGHT, i.DURATION_MS, i.META_JSON,
        STANDARD_HASH(NVL(DBMS_LOB.SUBSTR(i.CONTENT, 4000, 1), i.ITEM_KEY), 'SHA256'),
        a.CREATE_BY, NVL(i.CREATE_TIME, SYSDATE)
      );

      INSERT INTO DP_DATASET_VERSION_ITEM (
        ID, DATASET_VERSION_ID, ITEM_ID, ITEM_VERSION_ID, ITEM_NO
      ) VALUES (
        SEQ_DP_ID.NEXTVAL, v_ver_id, v_item_id, v_iv_id, v_cnt
      );
    END LOOP;

    UPDATE DP_DATASET_VERSION SET ITEM_COUNT = v_cnt WHERE ID = v_ver_id;
    UPDATE DP_DATASET SET CURRENT_VERSION_ID = v_ver_id WHERE ID = v_ds_id;

    v_ds_cnt   := v_ds_cnt + 1;
    v_item_cnt := v_item_cnt + v_cnt;
  END LOOP;

  -- ---------------- 模板 ----------------
  FOR t IN (SELECT * FROM AN_TEMPLATE s
             WHERE NOT EXISTS (SELECT 1 FROM DP_TEMPLATE p WHERE p.TEMPLATE_CODE = s.TEMPLATE_CODE)
             ORDER BY s.ID) LOOP
    v_tpl_id := SEQ_DP_ID.NEXTVAL;
    INSERT INTO DP_TEMPLATE (
      ID, TEMPLATE_CODE, TEMPLATE_NAME, DATA_TYPE, TASK_TYPE, LABEL_SET_ID,
      SCHEMA_JSON, VERSION_NO, STATUS, DESCRIPTION, CREATE_BY, CREATE_TIME,
      UPDATE_BY, UPDATE_TIME
    ) VALUES (
      v_tpl_id, t.TEMPLATE_CODE, t.TEMPLATE_NAME, t.DATA_TYPE, t.TASK_TYPE, NULL,
      t.SCHEMA_JSON, 1,
      CASE WHEN t.STATUS IN ('DRAFT','PUBLISHED','OFFLINE') THEN t.STATUS ELSE 'DRAFT' END,
      t.DESCRIPTION, t.CREATE_BY, NVL(t.CREATE_TIME, SYSDATE),
      t.UPDATE_BY, t.UPDATE_TIME
    );
    v_tpl_cnt := v_tpl_cnt + 1;
  END LOOP;

  -- ---------------- 规范 ----------------
  FOR g IN (SELECT g.*, t.TEMPLATE_CODE
              FROM AN_GUIDELINE g
              JOIN AN_TEMPLATE t ON t.ID = g.TEMPLATE_ID
             ORDER BY g.ID) LOOP
    SELECT COUNT(*) INTO v_cnt
      FROM DP_GUIDELINE dg
      JOIN DP_TEMPLATE dt ON dt.ID = dg.TEMPLATE_ID
     WHERE dt.TEMPLATE_CODE = g.TEMPLATE_CODE
       AND dg.VERSION_NO = g.VERSION;
    IF v_cnt = 0 THEN
      SELECT ID INTO v_tpl_id FROM DP_TEMPLATE WHERE TEMPLATE_CODE = g.TEMPLATE_CODE;
      INSERT INTO DP_GUIDELINE (
        ID, TEMPLATE_ID, VERSION_NO, TITLE, CONTENT, EXAMPLES_JSON,
        STATUS, EFFECTIVE_TIME, CREATE_BY, CREATE_TIME
      ) VALUES (
        SEQ_DP_ID.NEXTVAL, v_tpl_id, g.VERSION, g.TITLE, g.CONTENT, g.EXAMPLES_JSON,
        CASE WHEN g.STATUS IN ('DRAFT','PUBLISHED','OFFLINE') THEN g.STATUS ELSE 'DRAFT' END,
        g.EFFECTIVE_TIME, g.CREATE_BY, NVL(g.CREATE_TIME, SYSDATE)
      );
      v_gd_cnt := v_gd_cnt + 1;
    END IF;
  END LOOP;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[dp-migrate]: 数据集=' || v_ds_cnt
    || '，样本=' || v_item_cnt
    || '，模板=' || v_tpl_cnt
    || '，规范=' || v_gd_cnt);
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[dp-migrate]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  迁移自检（期望：DP_DATASET=4，DP_ITEM=12，冻结版本=4，模板=6）
PROMPT ============================================================
SELECT COUNT(*) AS DP_DATASET_CNT FROM DP_DATASET;
SELECT COUNT(*) AS DP_ITEM_CNT FROM DP_ITEM;
SELECT COUNT(*) AS DP_FROZEN_VER_CNT FROM DP_DATASET_VERSION WHERE STATUS = 'FROZEN';
SELECT COUNT(*) AS DP_VER_ITEM_CNT FROM DP_DATASET_VERSION_ITEM;
SELECT COUNT(*) AS DP_TEMPLATE_CNT FROM DP_TEMPLATE;
SELECT COUNT(*) AS DP_GUIDELINE_CNT FROM DP_GUIDELINE;
SELECT COUNT(*) AS LEGACY_DS_CNT FROM DP_DATASET WHERE LEGACY_ID IS NOT NULL;
