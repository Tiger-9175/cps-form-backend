-- ============================================================================
--  V5.9_017_mdm_mapping_v1_backfill.sql
--  为存量采集视图补录 V1 映射版本
--
--  ★ 问题
--    用户实测：某视图「映射版本」里只能看到 V2、V3，没有 V1。
--    原因：升版基准原先取 DG_MDM_SOURCE_VIEW.MAPPING_VERSION，
--    而该字段在 V5.9_016 里被初始化为 1，存量视图在版本化之前就已存在映射，
--    于是第一次改映射直接算出 V2，V1 永远没被写档。
--    （逻辑已在 MdmSourceViewServiceImpl 修正为「以历史表最大版次为基准」）
--
--  ★ 本脚本做什么
--    对有映射、但没有 V1 记录的视图，补一条 V1：
--      MAPPINGS_JSON = '[]'（当时的内容已无法还原）
--      CHANGE_DESC   = '版本化前的初始配置（内容未留档）'
--    这样版本序列连续（V1→V2→V3），界面上能看到「V1 是起点，但当时没留内容」。
--
--  ★ 为什么不补真实内容
--    现在的 DG_MDM_FIELD_MAPPING 存的是最新一版（V3）的映射，
--    用它冒充 V1 会误导（看起来 V1 就有 spec/unit 字段，实际当时没有）。
--    诚实标注「未留档」比伪造内容更合理。
--
--  幂等：NOT EXISTS 保护，重复执行不会重复插入
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 80
SET LINESIZE 180

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  N NUMBER := 0;
  M NUMBER := 0;
BEGIN
  FOR r IN (
    SELECT v.ID, v.DOMAIN_ID,
           (SELECT COUNT(*) FROM DG_MDM_FIELD_MAPPING f WHERE f.SOURCE_VIEW_ID = v.ID) AS MC
      FROM DG_MDM_SOURCE_VIEW v
     WHERE EXISTS (SELECT 1 FROM DG_MDM_FIELD_MAPPING f WHERE f.SOURCE_VIEW_ID = v.ID)
       AND NOT EXISTS (SELECT 1 FROM DG_MDM_MAPPING_VERSION mv
                        WHERE mv.SOURCE_VIEW_ID = v.ID AND mv.VERSION_NO = 1)
  ) LOOP
    INSERT INTO DG_MDM_MAPPING_VERSION (
      ID, SOURCE_VIEW_ID, DOMAIN_ID, VERSION_NO,
      MAPPINGS_JSON, MAPPING_COUNT, CHANGE_DESC, CREATE_BY, CREATE_TIME
    ) VALUES (
      SEQ_DG_MDM_MAPPING_VERSION.NEXTVAL,
      r.ID, r.DOMAIN_ID, 1,
      '[]', r.MC,
      '版本化前的初始配置（内容未留档）',
      'SYSTEM', SYSDATE
    );
    N := N + 1;
  END LOOP;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('补录 V1 的视图数: ' || N);

  -- 顺带把视图的当前版本号与历史表最大版次对齐（防止两者漂移）
  FOR r IN (
    SELECT v.ID, v.MAPPING_VERSION,
           (SELECT MAX(VERSION_NO) FROM DG_MDM_MAPPING_VERSION mv WHERE mv.SOURCE_VIEW_ID = v.ID) AS MAX_NO
      FROM DG_MDM_SOURCE_VIEW v
     WHERE (SELECT MAX(VERSION_NO) FROM DG_MDM_MAPPING_VERSION mv WHERE mv.SOURCE_VIEW_ID = v.ID) IS NOT NULL
       AND NVL(v.MAPPING_VERSION, 0) <> (SELECT MAX(VERSION_NO) FROM DG_MDM_MAPPING_VERSION mv WHERE mv.SOURCE_VIEW_ID = v.ID)
  ) LOOP
    UPDATE DG_MDM_SOURCE_VIEW SET MAPPING_VERSION = r.MAX_NO WHERE ID = r.ID;
    M := M + 1;
  END LOOP;
  COMMIT;
  DBMS_OUTPUT.PUT_LINE('版本号对齐的视图数: ' || M);
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：所有视图的版本序列
PROMPT ============================================================
COL VIEW_NAME FORMAT A24
SELECT v.ID, v.VIEW_NAME,
       NVL(TO_CHAR(v.MAPPING_VERSION), '-') AS 当前版次,
       (SELECT COUNT(*) FROM DG_MDM_MAPPING_VERSION mv WHERE mv.SOURCE_VIEW_ID = v.ID) AS 历史条数,
       (SELECT LISTAGG(mv.VERSION_NO, ',') WITHIN GROUP (ORDER BY mv.VERSION_NO)
          FROM DG_MDM_MAPPING_VERSION mv WHERE mv.SOURCE_VIEW_ID = v.ID) AS 版次列表
  FROM DG_MDM_SOURCE_VIEW v
 ORDER BY v.ID;

EXIT
