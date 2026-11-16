-- ============================================================================
--  64b-post-restore-dg-menu-add-plain.sql
--  与 64 脚本内容等价，但改写为「纯 SQL」形态，便于在 DBeaver / Navicat /
--  PL-SQL Developer 等图形客户端中直接全选执行（不需要 SQL*Plus 的
--  SET DEFINE OFF / PROMPT / PL/SQL 匿名块）。
--
--  内容：为「数据治理」(cps-dg) 补 2 个分组 + 10 个栏目
--  幂等：先按 MENU_CODE 精确删除再插入，可重复执行
--
--  ★ 执行库：平台库（app_menu 所在），dev 环境为
--      jdbc:oracle:thin:@168.168.8.3:1521:orcl   user=cfcustomdev
--  ★ 执行后自检期望：cps-dg 下 分组 14 / 栏目 42
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 0) 幂等清理（仅本次 12 条）
-- ---------------------------------------------------------------------------
DELETE FROM APP_MENU
 WHERE MENU_CODE IN (
   'cps-dg.governance-score', 'cps-dg.audit-report',
   'cps-dg.quality-alert-rule', 'cps-dg.quality-derived-rule',
   'cps-dg.quality-warehouse-rule', 'cps-dg.quality-sampling-log',
   'cps-dg.asset-search',
   'cps-dg.changes', 'cps-dg.impact-analysis',
   'cps-dg.group-change', 'cps-dg.group-system-settings',
   'cps-dg.system-settings'
 );

-- ---------------------------------------------------------------------------
-- 1) 新增 2 个二级分组：变更管理(130) / 系统设置(140)
-- ---------------------------------------------------------------------------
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
       1, 'cps-dg.group-' || g.GRP_KEY, 'dg0000000000000000000000000000', NULL, NULL, NULL, '1',
       g.GRP_NAME, '1', 'data', NULL, g.GRP_SORT, 'ORG_ROOT',
       '1', '0', NULL, 0,
       '8a58a6d96c9d56f5016c9d69e815014a/dg0000000000000000000000000000/dgG' || LPAD(g.GRP_SORT, 29, '0'),
       '000001/000005/' || LPAD(g.GRP_SORT, 6, '0'),
       'N', 3,
       '1', 'mainframe', '1', '0', '0',
       '0', NULL, '0', NULL, '1'
  FROM (
    SELECT '130' AS GRP_SORT, 'change'          AS GRP_KEY, '变更管理' AS GRP_NAME FROM DUAL
    UNION ALL
    SELECT '140',             'system-settings',             '系统设置'           FROM DUAL
  ) g;

-- ---------------------------------------------------------------------------
-- 2) 新增 10 个叶子栏目（ID 序号续 33~42，与既有 1~32 不冲突）
--    MENU_URL = /dg + 去连字符 path；COMPONENT 直连 DbMonitorIndex
-- ---------------------------------------------------------------------------
INSERT INTO APP_MENU (
  ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
  VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
  MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
  APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
  MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
  DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
)
SELECT 'dgL' || LPAD(32 + x.RN, 29, '0'),
       SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
       1, 'cps-dg.' || x.ITEM_PATH, 'dgG' || LPAD(x.GRP_SORT, 29, '0'),
       '/dg' || REPLACE(x.ITEM_PATH, '-', ''),
       'project/pages/avicit/form/dataGovernance/index/DbMonitorIndex',
       NULL, '1',
       x.ITEM_TITLE, '1', 'file', NULL,
       x.ITEM_SORT, 'ORG_ROOT',
       '1', '0', NULL, 0,
       '8a58a6d96c9d56f5016c9d69e815014a/dg0000000000000000000000000000/dgG'
         || LPAD(x.GRP_SORT, 29, '0') || '/dgL' || LPAD(32 + x.RN, 29, '0'),
       '000001/000005/' || LPAD(x.GRP_SORT, 6, '0') || '/' || LPAD(x.ITEM_SORT, 6, '0'),
       'Y', 4,
       '1', 'mainframe', '1', '0', '0',
       '0', NULL, '0', NULL, '1'
  FROM (
    SELECT ROWNUM AS RN, d.*
      FROM (
        SELECT '10'  AS GRP_SORT, '40'  AS ITEM_SORT, 'governance-score'       AS ITEM_PATH, '治理评分' AS ITEM_TITLE FROM DUAL
        UNION ALL SELECT '10',  '50',  'audit-report',            '合规报告' FROM DUAL
        UNION ALL SELECT '20',  '70',  'quality-alert-rule',      '预警规则' FROM DUAL
        UNION ALL SELECT '20',  '80',  'quality-derived-rule',    '派生规则' FROM DUAL
        UNION ALL SELECT '20',  '90',  'quality-warehouse-rule',  '数仓规则' FROM DUAL
        UNION ALL SELECT '20',  '100', 'quality-sampling-log',    '抽样日志' FROM DUAL
        UNION ALL SELECT '110', '40',  'asset-search',            '资产检索' FROM DUAL
        UNION ALL SELECT '130', '10',  'changes',                 '变更日志' FROM DUAL
        UNION ALL SELECT '130', '20',  'impact-analysis',         '影响分析' FROM DUAL
        UNION ALL SELECT '140', '10',  'system-settings',         '系统设置' FROM DUAL
      ) d
  ) x;

COMMIT;

-- ---------------------------------------------------------------------------
-- 3) 自检（期望：分组 14 / 栏目 42；新增明细 12 行）
-- ---------------------------------------------------------------------------
SELECT TREE_LEVEL,
       CASE TREE_LEVEL WHEN 2 THEN '一级' WHEN 3 THEN '分组' ELSE '栏目' END AS LVL,
       COUNT(*) AS CNT
  FROM APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg%'
 GROUP BY TREE_LEVEL
 ORDER BY TREE_LEVEL;

SELECT MENU_NAME, MENU_CODE, MENU_URL, TREE_LEVEL, TREE_SORTS
  FROM APP_MENU
 WHERE MENU_CODE IN (
   'cps-dg.group-change', 'cps-dg.group-system-settings',
   'cps-dg.governance-score', 'cps-dg.audit-report',
   'cps-dg.quality-alert-rule', 'cps-dg.quality-derived-rule',
   'cps-dg.quality-warehouse-rule', 'cps-dg.quality-sampling-log',
   'cps-dg.asset-search', 'cps-dg.changes', 'cps-dg.impact-analysis',
   'cps-dg.system-settings'
 )
 ORDER BY TREE_SORTS;

-- ---------------------------------------------------------------------------
-- 回滚：
-- DELETE FROM APP_MENU WHERE MENU_CODE IN (
--   'cps-dg.group-change','cps-dg.group-system-settings',
--   'cps-dg.governance-score','cps-dg.audit-report',
--   'cps-dg.quality-alert-rule','cps-dg.quality-derived-rule',
--   'cps-dg.quality-warehouse-rule','cps-dg.quality-sampling-log',
--   'cps-dg.asset-search','cps-dg.changes','cps-dg.impact-analysis',
--   'cps-dg.system-settings');
-- COMMIT;
-- ---------------------------------------------------------------------------
