-- ============================================================================
--  66-add-missing-4-menus.sql
--  补齐「数据治理」缺失的 4 个栏目（库内基线与 60 脚本的 32 项差 4 项）
--
--  现状核对（2026-11-07 实测）：
--    60 脚本定义了 32 个栏目，但库内仅有 28 个，缺以下 4 个：
--      · 数据安全   → 安全总览      security-overview      （该组只剩 安全治理/安全策略）
--      · 数据标准   → 业务术语管理   terminology-management （该组只剩 标准管理/标准应用）
--      · 数据标准   → 数据元管理     data-element
--      · 数据标准   → 参考数据管理   reference-data
--    这也是「术语等模块没有上线」的直接原因 —— 菜单记录从未入库。
--
--  说明：
--    · 4 个栏目对应的容器组件均已存在且已在 menuConfig 中可见：
--        SecurityOverviewContainer / TerminologyManagementContainer /
--        DataElementContainer / ReferenceDataContainer
--    · 沿用 64 脚本口径：直连 DbMonitorIndex、MENU_URL=/dg+去连字符、OFF_SITE_REDIRECT=NULL
--    · ID 续号 43~46（33~42 已被 64 脚本占用）
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=CPS5ALL
--     docker cp 66-add-missing-4-menus.sql oracletrae:/tmp/66.sql
--     docker exec oracletrae bash -lc "sqlplus -s system/oracle@//localhost:1521/XEPDB1 @/tmp/66.sql"
--
--  幂等：先按 MENU_CODE 精确删除再插入
--  回滚：DELETE FROM APP_MENU WHERE MENU_CODE IN (4 条);
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 200

ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_cnt NUMBER;
BEGIN
  DELETE FROM APP_MENU
   WHERE MENU_CODE IN (
     'cps-dg.security-overview',
     'cps-dg.terminology-management',
     'cps-dg.data-element',
     'cps-dg.reference-data'
   );

  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'dgL' || LPAD(42 + x.RN, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-dg.' || x.ITEM_PATH, 'dgG' || LPAD(x.GRP_SORT, 29, '0'),
         '/dg' || REPLACE(x.ITEM_PATH, '-', ''),
         'project/pages/avicit/form/dataGovernance/index/DbMonitorIndex',
         NULL, '1',
         x.ITEM_TITLE, '1', 'file', NULL,
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         '8a58a6d96c9d56f5016c9d69e815014a/dg0000000000000000000000000000/dgG'
           || LPAD(x.GRP_SORT, 29, '0') || '/dgL' || LPAD(42 + x.RN, 29, '0'),
         '000001/000005/' || LPAD(x.GRP_SORT, 6, '0') || '/' || LPAD(x.ITEM_SORT, 6, '0'),
         'Y', 4,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT ROWNUM AS RN, d.*
        FROM (
          SELECT '30'  AS GRP_SORT, '10' AS ITEM_SORT, 'security-overview'      AS ITEM_PATH, '安全总览'     AS ITEM_TITLE FROM DUAL
          UNION ALL SELECT '80',  '30', 'terminology-management', '业务术语管理' FROM DUAL
          UNION ALL SELECT '80',  '40', 'data-element',           '数据元管理'   FROM DUAL
          UNION ALL SELECT '80',  '50', 'reference-data',         '参考数据管理' FROM DUAL
        ) d
    ) x;

  SELECT COUNT(*) INTO v_cnt FROM APP_MENU WHERE MENU_CODE LIKE 'cps-dg%' AND TREE_LEVEL = 4;
  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[menu-add-4]: 补齐完成，cps-dg 栏目总数 = ' || v_cnt);
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[menu-add-4]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：cps-dg 结构（期望：分组 14 / 栏目 42）
PROMPT ============================================================
SELECT TREE_LEVEL,
       CASE TREE_LEVEL WHEN 2 THEN '一级' WHEN 3 THEN '分组' ELSE '栏目' END AS LVL,
       COUNT(*) AS CNT
  FROM APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg%'
 GROUP BY TREE_LEVEL
 ORDER BY TREE_LEVEL;

PROMPT
PROMPT 各分组栏目数（数据安全应为 3，数据标准应为 5）
PROMPT
COL GRP FORMAT A16
SELECT g.MENU_NAME AS GRP, g.TREE_SORT, COUNT(m.ID) AS CNT
  FROM APP_MENU g
  LEFT JOIN APP_MENU m ON m.PARENT_ID = g.ID AND m.TREE_LEVEL = 4
 WHERE g.MENU_CODE LIKE 'cps-dg%' AND g.TREE_LEVEL = 3
 GROUP BY g.MENU_NAME, g.TREE_SORT
 ORDER BY g.TREE_SORT;
