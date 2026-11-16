-- ============================================================================
--  65-check-dg-menu.sql   （只读核对脚本，不修改任何数据）
--
--  用途：确认「数据治理」在平台门户菜单表 app_menu 中的现状，
--        用于排查「菜单配好了但门户看不到」。
--
--  执行位置：**平台库**（app_menu 所在库）
--      dev：jdbc:oracle:thin:@168.168.8.3:1521:orcl   user=cfcustomdev
--      登录后直接 @本文件 即可，无需切换 schema（表就在当前用户下）。
--
--  背景：门户菜单由平台服务 avicit-platform6-msystem 提供：
--      GET /api/appsys/menu/getSubMenuTree/{appId}/{parentId}
--      → SELECT ... FROM app_menu WHERE PARENT_ID = ? [AND MAIN_SITE = ?] [AND MENU_TYPE = ?]
--      → 仅当 TREE_LEAF='N' 时才递归加载子节点（AppMenuServiceImpl#getSubMenuTree）
--  因此「父节点 TREE_LEAF 写错」会导致子菜单永不显示。
-- ============================================================================

SET PAGESIZE 200
SET LINESIZE 220
SET FEEDBACK OFF

PROMPT
PROMPT ============================================================
PROMPT 1) 数据治理菜单总量（基线：一级 1 / 分组 12 / 栏目 32 = 45）
PROMPT    执行过 64 脚本后应为：分组 14 / 栏目 42
PROMPT ============================================================
SELECT TREE_LEVEL,
       CASE TREE_LEVEL WHEN 2 THEN '一级(数据治理)'
                       WHEN 3 THEN '分组'
                       ELSE '栏目(叶子)' END AS LVL,
       COUNT(*) AS CNT
  FROM APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg%'
 GROUP BY TREE_LEVEL
 ORDER BY TREE_LEVEL;

PROMPT
PROMPT ============================================================
PROMPT 2) 本次待新增的 10 个栏目 + 2 个分组是否已存在
PROMPT    （全部为 0 行 = 尚未执行 64 脚本，这正是门户看不到的原因）
PROMPT ============================================================
SELECT MENU_NAME, MENU_CODE, TREE_LEVEL, TREE_SORTS, IS_HIDDEN, TREE_LEAF
  FROM APP_MENU
 WHERE MENU_CODE IN (
   'cps-dg.governance-score', 'cps-dg.audit-report',
   'cps-dg.quality-alert-rule', 'cps-dg.quality-derived-rule',
   'cps-dg.quality-warehouse-rule', 'cps-dg.quality-sampling-log',
   'cps-dg.asset-search',
   'cps-dg.changes', 'cps-dg.impact-analysis',
   'cps-dg.group-change', 'cps-dg.group-system-settings',
   'cps-dg.system-settings'
 )
 ORDER BY TREE_SORTS;

PROMPT
PROMPT ============================================================
PROMPT 3) 「数据治理」全部菜单明细（核对 TREE_LEAF / MAIN_SITE / MENU_TYPE / IS_HIDDEN）
PROMPT    ★ 分组必须是 TREE_LEAF='N'，否则平台不会加载其子菜单
PROMPT    ★ MAIN_SITE 必须与门户 appId 一致（60/64 脚本写 '1'）
PROMPT    ★ MENU_TYPE 必须与前端 getSubMenuTree 传入的类型一致（60/64 脚本写 '1'）
PROMPT ============================================================
SELECT CASE TREE_LEVEL WHEN 2 THEN '一级' WHEN 3 THEN ' 分组' ELSE '   栏目' END AS LVL,
       SUBSTR(MENU_NAME, 1, 26) AS MENU_NAME,
       MENU_CODE,
       TREE_SORTS,
       TREE_LEAF,
       MAIN_SITE,
       MENU_TYPE,
       IS_HIDDEN,
       SUBSTR(NVL(OFF_SITE_REDIRECT, MENU_URL), 1, 60) AS URL_OR_REDIRECT
  FROM APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg%'
 ORDER BY TREE_SORTS, TREE_SORT;

PROMPT
PROMPT ============================================================
PROMPT 4) 门户菜单关键字段取值分布（确认脚本里的 '1' 与本环境是否一致）
PROMPT ============================================================
SELECT MAIN_SITE, MENU_TYPE, IS_HIDDEN, TREE_LEAF, COUNT(*) AS CNT
  FROM APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg%'
 GROUP BY MAIN_SITE, MENU_TYPE, IS_HIDDEN, TREE_LEAF
 ORDER BY MAIN_SITE, MENU_TYPE;

PROMPT
PROMPT ============================================================
PROMPT 5) 同级参照：其它一级菜单（如「个人事务」）的分组是怎么写的
PROMPT    用于比对 MAIN_SITE / MENU_TYPE / TREE_LEVEL 的既有口径
PROMPT ============================================================
SELECT SUBSTR(MENU_NAME, 1, 22) AS MENU_NAME,
       MENU_CODE, TREE_LEVEL, TREE_LEAF, MAIN_SITE, MENU_TYPE, IS_HIDDEN,
       SUBSTR(MENU_URL, 1, 30) AS MENU_URL
  FROM APP_MENU
 WHERE PARENT_ID = '8a58a6d96c9d56f5016c9d69e815014a'   -- root_portal
 ORDER BY TREE_SORT;

PROMPT
PROMPT ============================================================
PROMPT  判读提示：
PROMPT   · 第 1 段显示 12 分组 / 32 栏目 → 只有 60 脚本的基线；
PROMPT   · 第 2 段返回 0 行 → 64 脚本未执行（门户自然看不到新增菜单）；
PROMPT   · 第 2 段有行但门户仍不显示 → 看第 3 段：
PROMPT       分组 TREE_LEAF='Y'（错）、IS_HIDDEN='1'、MAIN_SITE≠门户 appId、
PROMPT       MENU_TYPE≠前端传值，任一命中都会导致不渲染。
PROMPT ============================================================
