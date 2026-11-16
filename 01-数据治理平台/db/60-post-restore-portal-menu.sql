-- ============================================================================
--  60-post-restore-portal-menu.sql
--  门户菜单种子：在 root_portal 下、与「个人事务」同级新增一级菜单「数据治理」(cps-dg)
--  并全量映射数据治理前端（data-governance-web）侧边栏：12 个分组 / 32 个栏目
--
--  依据（全部实测，非推断）：
--    1) 菜单数据表 = CPS5ALL.APP_MENU（52 列；PK=ID；NOT NULL=ID/VERSION/PARENT_ID）
--    2) 门户根节点 root_portal = 8a58a6d96c9d56f5016c9d69e815014a（TREE_LEVEL=1、TREE_SORTS='000001'）
--    3) 「个人事务」= 8a69e8f28199f68d0181a3fd04c30c97（TREE_LEVEL=2、TREE_SORT=4、
--       TREE_SORTS='000001/000004'、MENU_URL/COMPONENT 均 NULL —— 分组节点无 URL）
--    4) 叶子标准组合（照抄「通讯录」）：IS_ROUTE=1、IS_KEEP_ALIVE=1、APP_ID=1、
--       CPS_MENU_OPEN_MODE=mainframe、CPS_MENU_STATUS=1、SITE_TYPE=0、MAIN_SITE=1、
--       MICRO_APP_ID=NULL、ORG_IDENTITY=ORG_ROOT、IS_HIDDEN=0、PERM_NUM=0、TREE_LEAF=Y
--    5) iframe 承载：COMPONENT='platform/pages/iframe/SysIframePage'
--       + OFF_SITE_REDIRECT='http://localhost:9528/db-monitor?platform=admin&menu=<path>&embed=1'
--       （APP_ID 必须 = 门户 appid 1；写子应用 id 会走 wujie 分支并把门户菜单整体覆盖）
--    6) TREE_LEVEL=4 在库中真实存在（后台 14 条 / 前台 1 条）→ 三级结构可用
--    7) 栏目清单取自 data-governance-web/src/config/menuConfig.js 的 adminMenuGroups
--       （只取未 hidden 的；data-service / change / system-settings 三组全部 hidden，故不建）
--
--  ★ SQL*Plus 陷阱：URL 里的 & 会被当作替换变量 → 必须 SET DEFINE OFF
--
--  幂等：以 MENU_CODE='cps-dg' 为守卫，已存在则整体跳过
--  回滚：见同目录说明 —— DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-dg%';
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 200

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_cnt      NUMBER;
  v_root     CONSTANT VARCHAR2(50) := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_dg       CONSTANT VARCHAR2(50) := 'dg0000000000000000000000000000';    -- 新的「数据治理」
  v_root_pfx CONSTANT VARCHAR2(20) := '000001';
  v_dg_sort  CONSTANT NUMBER       := 5;                                     -- 紧随「个人事务」(4)
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM APP_MENU WHERE MENU_CODE = 'cps-dg';
  IF v_cnt > 0 THEN
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[portal-menu]: 已存在 cps-dg 菜单，本次跳过（幂等）');
    RETURN;
  END IF;

  ---------------------------------------------------------------------------
  -- 1) 一级菜单「数据治理」（与「个人事务」同级，TREE_LEVEL=2，分组节点无 URL）
  ---------------------------------------------------------------------------
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  ) VALUES (
    v_dg, SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
    1, 'cps-dg', v_root, NULL, NULL, NULL, '1',
    '数据治理', '1', 'avic-storage-2', NULL, v_dg_sort, 'ORG_ROOT',
    '1', '0', NULL, 0, v_root || '/' || v_dg, v_root_pfx || '/' || LPAD(v_dg_sort, 6, '0'),
    'N', 2,
    '1', 'mainframe', '1', '0', '0',
    '0', NULL, '0', NULL, '1');

  ---------------------------------------------------------------------------
  -- 2) 12 个二级分组（对应 dg-web adminMenuGroups 中「有可见栏目」的分组）
  ---------------------------------------------------------------------------
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'dgG' || LPAD(g.GRP_SORT, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-dg.' || g.GRP_KEY, v_dg, NULL, NULL, NULL, '1',
         g.GRP_NAME, '1', 'data', NULL, g.GRP_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_dg || '/' || 'dgG' || LPAD(g.GRP_SORT, 29, '0'),
         v_root_pfx || '/' || LPAD(v_dg_sort, 6, '0') || '/' || LPAD(g.GRP_SORT, 6, '0'),
         'N', 3,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT '10'  AS GRP_SORT, 'data-overview'    AS GRP_KEY, '数据总览'   AS GRP_NAME FROM DUAL UNION ALL
      SELECT '20',  'data-quality',     '数据质量'   FROM DUAL UNION ALL
      SELECT '30',  'data-security',    '数据安全'   FROM DUAL UNION ALL
      SELECT '40',  'metadata',         '元数据管理' FROM DUAL UNION ALL
      SELECT '50',  'data-modeling',    '数据建模'   FROM DUAL UNION ALL
      SELECT '60',  'mdm',              '主数据管理' FROM DUAL UNION ALL
      SELECT '70',  'lineage',          '血缘与关系' FROM DUAL UNION ALL
      SELECT '80',  'data-standard',    '数据标准'   FROM DUAL UNION ALL
      SELECT '90',  'governance',       '治理运营'   FROM DUAL UNION ALL
      SELECT '100', 'document',         '文档管理'   FROM DUAL UNION ALL
      SELECT '110', 'asset-catalog',    '资产目录'   FROM DUAL UNION ALL
      SELECT '120', 'data-integration', '数据集成'   FROM DUAL
    ) g;

  ---------------------------------------------------------------------------
  -- 3) 32 个叶子栏目（iframe 打开 dg-web；MENU_URL 非空否则点击被前端拦下）
  ---------------------------------------------------------------------------
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'dgL' || LPAD(x.SEQ, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-dg.' || x.ITEM_PATH, 'dgG' || LPAD(x.GRP_SORT, 29, '0'),
         '/dg-' || x.ITEM_PATH,
         'platform/pages/iframe/SysIframePage',
         NULL, '1',
         x.ITEM_TITLE, '1', 'file',
         'http://localhost:9528/db-monitor?platform=admin&menu=' || x.ITEM_PATH || '&embed=1',
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_dg || '/' || 'dgG' || LPAD(x.GRP_SORT, 29, '0')
                || '/' || 'dgL' || LPAD(x.SEQ, 29, '0'),
         v_root_pfx || '/' || LPAD(v_dg_sort, 6, '0') || '/' || LPAD(x.GRP_SORT, 6, '0')
                    || '/' || LPAD(x.ITEM_SORT, 6, '0'),
         'Y', 4,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT ROWNUM                                                          AS SEQ,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 1)                      AS GRP_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 2)                      AS ITEM_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 3)                      AS ITEM_PATH,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 4)                      AS ITEM_TITLE
        FROM TABLE(sys.odcivarchar2list(
          -- 数据总览
          '10|10|dashboard|仪表盘总览',
          '10|20|sop-center|SOP操作流程',
          '10|30|platform-architecture|平台架构图',
          -- 数据质量（6 栏目，当前主线）
          '20|10|quality-monitor|质量总览',
          '20|20|quality-rule|监控配置',
          '20|30|quality-task|检查任务',
          '20|40|quality-govern|质量问题',
          '20|50|quality-fix|整改中心',
          '20|60|data-profiling|数据画像',
          -- 数据安全
          '30|10|security-overview|安全总览',
          '30|20|security-governance|安全治理',
          '30|30|security-policy|安全策略',
          -- 元数据管理
          '40|10|meta-workspace|元数据工作台',
          '40|20|meta-config|配置与字典',
          -- 数据建模
          '50|10|concept-model|概念建模',
          '50|20|logical-model|逻辑建模',
          '50|30|model-design|物理建模',
          -- 主数据管理
          '60|10|mdm-dashboard|主数据管理',
          -- 血缘与关系
          '70|10|lineage-analysis|血缘分析',
          '70|20|relation-manage|关系管理',
          -- 数据标准
          '80|10|standard-manage|标准管理',
          '80|20|standard-apply|标准应用',
          '80|30|terminology-management|业务术语管理',
          '80|40|data-element|数据元管理',
          '80|50|reference-data|参考数据管理',
          -- 治理运营
          '90|10|governance-calendar|治理日历',
          -- 文档管理
          '100|10|document-manage|文档管理',
          -- 资产目录
          '110|10|asset-overview|资产总览',
          '110|20|asset-governance|资产治理',
          '110|30|asset-operations|资产运营',
          -- 数据集成
          '120|10|datasource-config|数据源管理',
          '120|20|etl-pipeline|ETL管道管理'
        )) c
    ) x;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[portal-menu]: 「数据治理」(cps-dg) 写入完成'
                       || ' (一级 1 / 分组 12 / 栏目 32)');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[portal-menu]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：本次写入结果（期望 1 / 12 / 32，合计 45）
PROMPT ============================================================
SELECT TREE_LEVEL,
       CASE TREE_LEVEL WHEN 2 THEN '一级(数据治理)' WHEN 3 THEN '分组' ELSE '栏目(叶子)' END AS LVL,
       COUNT(*) AS CNT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg%'
 GROUP BY TREE_LEVEL ORDER BY TREE_LEVEL;

PROMPT
PROMPT ==== 一级菜单与「个人事务」并列（同父节点 root_portal）====
SELECT TREE_SORT, MENU_NAME, MENU_CODE, TREE_SORTS, TREE_LEAF, TREE_LEVEL
  FROM CPS5ALL.APP_MENU
 WHERE PARENT_ID = '8a58a6d96c9d56f5016c9d69e815014a'
 ORDER BY TREE_SORT;

PROMPT
PROMPT ==== 叶子唯一性校验（期望 32 = 32 = 32，无重复）====
SELECT COUNT(*) AS LEAF_CNT,
       COUNT(DISTINCT MENU_URL) AS DISTINCT_URL,
       COUNT(DISTINCT OFF_SITE_REDIRECT) AS DISTINCT_REDIRECT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg.%' AND TREE_LEVEL = 4;

PROMPT
PROMPT ==== 叶子字段合规校验（期望 0 行异常）====
SELECT MENU_CODE, MENU_NAME, MENU_URL, COMPONENT, APP_ID, CPS_MENU_OPEN_MODE, MICRO_APP_ID
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg.%' AND TREE_LEVEL = 4
   AND (MENU_URL IS NULL OR COMPONENT IS NULL OR APP_ID <> '1'
        OR CPS_MENU_OPEN_MODE <> 'mainframe' OR MICRO_APP_ID IS NOT NULL
        OR OFF_SITE_REDIRECT NOT LIKE 'http://localhost:9528/db-monitor?%&embed=1');

EXIT
