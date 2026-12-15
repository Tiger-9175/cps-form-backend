-- ============================================================================
--  11-portal-menu-dp.sql
--  门户菜单增量：新增一级菜单「标注协作 V2」(cps-an2)
--
--  层级：
--    root_portal
--      └─ 标注协作 V2 cps-an2 (LEVEL=2, TREE_SORT=11)
--           ├─ 工作台 work (LEVEL=3)
--           │    ├─ my-tasks    我的任务     /dpmytasks
--           │    ├─ workbench   标注工作台   /dpworkbench
--           │    ├─ wallet      我的积分     /dpwallet
--           │    └─ guide       使用手册     /dpguide
--           ├─ 数据生产 produce (LEVEL=3)
--           │    ├─ datasets    数据集       /dpdatasets
--           │    ├─ templates   模板与规范   /dptemplates
--           │    ├─ tasks       任务管理     /dptasks
--           │    └─ qc          质检中心     /dpqc
--           ├─ 数据产品 product (LEVEL=3)
--           │    ├─ releases    发布物       /dpreleases
--           │    ├─ eval        评测集       /dpeval
--           │    ├─ kb          知识包       /dpkb
--           │    └─ training    训练包       /dptraining
--           └─ 运营治理 ops (LEVEL=3)
--                ├─ dashboard   运营看板     /dpdashboard
--                ├─ feedback    反馈中心     /dpfeedback
--                └─ lineage     数据血缘     /dplineage
--
--  约定：
--    · 叶子直连 COMPONENT='project/pages/avicit/form/dataproduct/index/DataProductIndex'
--    · MENU_URL='/dp' + 去连字符 path，壳按 path 反解菜单
--    · 分组节点 MENU_URL / COMPONENT 为 NULL、TREE_LEAF='N'
--    · 与旧 cps-an 同级；TREE_SORT=11 排在旧菜单后
--
--  幂等：先删 cps-an2% 再插入
--  回滚：DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-an2%'; COMMIT;
--  注意：执行前先确认旧 cps-an 菜单仍存在；切换后可隐藏旧菜单。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 220

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_root     CONSTANT VARCHAR2(50) := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_dp       CONSTANT VARCHAR2(50) := 'dp0000000000000000000000000000';    -- 一级「标注协作 V2」
  v_root_pfx CONSTANT VARCHAR2(20) := '000001';
  v_dp_sort  CONSTANT NUMBER       := 11;                                   -- 排在 cps-an(10) 后
  v_comp     CONSTANT VARCHAR2(200) := 'project/pages/avicit/form/dataproduct/index/DataProductIndex';
BEGIN
  DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-an2%';

  -- 一级菜单
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  ) VALUES (
    v_dp, SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
    1, 'cps-an2', v_root, NULL, NULL, NULL, '1',
    '标注协作 V2', '1', 'apps-line', NULL, v_dp_sort, 'ORG_ROOT',
    '1', '0', NULL, 0, v_root || '/' || v_dp, v_root_pfx || '/' || LPAD(v_dp_sort, 6, '0'),
    'N', 2,
    '1', 'mainframe', '1', '0', '0',
    '0', NULL, '0', NULL, '1');

  -- 二级分组
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'dpG' || LPAD(g.GRP_SORT, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-an2.' || g.GRP_KEY, v_dp, NULL, NULL, NULL, '1',
         g.GRP_NAME, '1', 'apps-line', NULL, g.GRP_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_dp || '/dpG' || LPAD(g.GRP_SORT, 29, '0'),
         v_root_pfx || '/' || LPAD(v_dp_sort, 6, '0') || '/' || LPAD(g.GRP_SORT, 6, '0'),
         'N', 3,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT '10' AS GRP_SORT, 'work' AS GRP_KEY, '工作台' AS GRP_NAME FROM DUAL UNION ALL
      SELECT '20',             'produce',          '数据生产'              FROM DUAL UNION ALL
      SELECT '30',             'product',          '数据产品'              FROM DUAL UNION ALL
      SELECT '40',             'ops',              '运营治理'              FROM DUAL
    ) g;

  -- 四级叶子
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'dpL' || LPAD(x.SEQ, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-an2.' || x.ITEM_PATH, 'dpG' || LPAD(x.GRP_SORT, 29, '0'),
         '/dp' || REPLACE(x.ITEM_PATH, '-', ''),
         v_comp,
         NULL, '1',
         x.ITEM_TITLE, '1', x.ITEM_ICON,
         NULL,
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_dp || '/dpG' || LPAD(x.GRP_SORT, 29, '0')
                || '/dpL' || LPAD(x.SEQ, 29, '0'),
         v_root_pfx || '/' || LPAD(v_dp_sort, 6, '0') || '/' || LPAD(x.GRP_SORT, 6, '0')
                    || '/' || LPAD(x.ITEM_SORT, 6, '0'),
         'Y', 4,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT ROWNUM AS SEQ,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 1) AS GRP_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 2) AS ITEM_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 3) AS ITEM_PATH,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 4) AS ITEM_TITLE,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 5) AS ITEM_ICON
        FROM TABLE(sys.odcivarchar2list(
          '10|10|my-tasks|我的任务|profile',
          '10|20|workbench|标注工作台|edit',
          '10|30|wallet|我的积分|wallet',
          '20|10|datasets|数据集|database',
          '20|20|templates|模板与规范|file-text',
          '20|30|tasks|任务管理|project',
          '20|40|qc|质检中心|audit',
          '30|10|releases|发布物|cloud-upload',
          '30|20|eval|评测集|experiment',
          '30|30|kb|知识包|folder-open',
          '30|40|training|训练包|bar-chart',
          '40|10|dashboard|运营看板|dashboard',
          '40|20|feedback|反馈中心|message',
          '40|30|lineage|数据血缘|apartment',
          '10|40|guide|使用手册|file-text'
        )) c
    ) x;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[dp-menu]: 「标注协作 V2」(cps-an2) 写入完成（1 一级 + 4 分组 + 15 叶子）');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[dp-menu]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  自检1：cps-an2 层级
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, TREE_LEVEL, TREE_SORT, MENU_URL
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-an2%'
 ORDER BY TREE_LEVEL, TREE_SORT;

PROMPT ============================================================
PROMPT  自检2：叶子字段合规（期望 0 行异常）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-an2.%' AND TREE_LEVEL = 4
   AND (MENU_URL IS NULL OR COMPONENT IS NULL OR APP_ID <> '1'
        OR CPS_MENU_OPEN_MODE <> 'mainframe' OR MICRO_APP_ID IS NOT NULL
        OR OFF_SITE_REDIRECT IS NOT NULL
        OR COMPONENT <> 'project/pages/avicit/form/dataproduct/index/DataProductIndex');
