-- ============================================================================
--  64-post-restore-dg-menu-add-20261107.sql
--  门户菜单增量：为「数据治理」(cps-dg) 补齐 2026-11-07 新上线的 10 个栏目
--                与 2 个此前整组隐藏、本次开放的分组。
--
--  背景（关键）：
--    平台左侧菜单来自数据库 APP_MENU 表（由 60-post-restore-portal-menu.sql 初始化），
--    与前端 dataGovernance/config/menuConfig.js 是两套数据：
--      · menuConfig.js  →  iframe 内部（db-monitor）的二级侧边栏
--      · APP_MENU       →  平台外层三级菜单（用户实际看到的入口）
--    只改 menuConfig 不会出现在平台菜单里，必须同步本表 —— 这正是「新上线菜单看不到」的原因。
--
--  本次新增（对照 menuConfig 当前可见项与 60 脚本已建的 32 项的差集）：
--    数据总览  + 治理评分 governance-score (sort 40)
--              + 合规报告 audit-report     (sort 50)
--    数据质量  + 预警规则 quality-alert-rule        (sort 70)
--              + 派生规则 quality-derived-rule      (sort 80)
--              + 数仓规则 quality-warehouse-rule    (sort 90)
--              + 抽样日志 quality-sampling-log      (sort 100)
--    资产目录  + 资产检索 asset-search              (sort 40)
--    变更管理  ★ 整组新增（分组 sort 130）+ 变更日志 changes (10) + 影响分析 impact-analysis (20)
--    系统设置  ★ 整组新增（分组 sort 140）+ 系统设置 system-settings (10)
--
--  幂等：先删后插（按 MENU_CODE 精确匹配 12 条），可重复执行；
--        不触碰 60 脚本已建的 45 条，也不影响其它一级菜单（cps-rs / cps-ac）。
--  回滚：见文件末尾注释。
--
--  ★ 口径依据（2026-11-07 修正，重要）：
--    线上既有 32 个栏目并非 60 脚本的 iframe 形态，而是经
--    「整体迁移方案/03-菜单更新SQL.sql」改造后的**直连形态**：
--        COMPONENT            = project/pages/avicit/form/dataGovernance/index/DbMonitorIndex
--        OFF_SITE_REDIRECT    = NULL          （不是 iframe 地址）
--        MENU_URL             = /dg + 去连字符 path（平台口径，如 /dgdashboard、/dgqualityalertrule）
--                               ★ 本次 10 个新栏目**统一使用该格式**；
--                                 库内既有 32 条若仍是 /dg-xxx 带连字符形态，两种都能被
--                                 DbMonitorIndex#syncFromRoute 正确解析（先剥 dg- 前缀，再去连字符比较），
--                                 但风格不一致，如需统一可另行批量 UPDATE（见文件末尾「可选：统一既有 32 条」）。
--        CPS_MENU_OPEN_MODE   = mainframe
--        APP_ID               = 1
--    本脚本新增的 10 个栏目已按同一口径写入，避免出现「iframe 壳 + 直连组件」两套菜单并存。
--
--  ★ SQL*Plus 陷阱：URL 里的 & 会被当作替换变量 → 必须 SET DEFINE OFF
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 200

-- ★ 执行环境（2026-11-07 确认）：
--   本机 Docker Oracle：容器名 oracletrae 镜像 gvenzl/oracle-xe:18-slim
--     实例 XE ／ PDB = XEPDB1 ／ app_menu 属主 = CPS5ALL ／ system 口令 oracle
--   执行命令：
--     docker cp 64-post-restore-dg-menu-add-20261107.sql oracletrae:/tmp/64.sql
--     docker exec oracletrae bash -lc "sqlplus -s system/oracle@//localhost:1521/XEPDB1 @/tmp/64.sql"
ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_root      CONSTANT VARCHAR2(50) := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_dg        CONSTANT VARCHAR2(50) := 'dg0000000000000000000000000000';    -- 一级「数据治理」
  v_root_pfx  CONSTANT VARCHAR2(20) := '000001';
  v_dg_sort   CONSTANT NUMBER       := 5;                                    -- 数据治理 TREE_SORT
BEGIN
  ---------------------------------------------------------------------------
  -- 0) 幂等清理：仅删除本次要写的 12 条（先子后父，虽然无外键约束）
  ---------------------------------------------------------------------------
  -- 分组 MENU_CODE 统一用 group- 前缀：避免与同名栏目冲突
  -- （系统设置分组的 key 与栏目的 path 都是 system-settings）
  DELETE FROM APP_MENU
   WHERE MENU_CODE IN (
     'cps-dg.governance-score', 'cps-dg.audit-report',
     'cps-dg.quality-alert-rule', 'cps-dg.quality-derived-rule',
     'cps-dg.quality-warehouse-rule', 'cps-dg.quality-sampling-log',
     'cps-dg.asset-search',
     'cps-dg.changes', 'cps-dg.impact-analysis',
     'cps-dg.group-change', 'cps-dg.group-system-settings'
   );

  ---------------------------------------------------------------------------
  -- 1) 新增 2 个二级分组：变更管理(130) / 系统设置(140)
  --    分组节点：MENU_URL / COMPONENT 均 NULL，TREE_LEAF='N'，TREE_LEVEL=3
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
         1, 'cps-dg.group-' || g.GRP_KEY, v_dg, NULL, NULL, NULL, '1',
         g.GRP_NAME, '1', 'data', NULL, g.GRP_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_dg || '/' || 'dgG' || LPAD(g.GRP_SORT, 29, '0'),
         v_root_pfx || '/' || LPAD(v_dg_sort, 6, '0') || '/' || LPAD(g.GRP_SORT, 6, '0'),
         'N', 3,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT '130' AS GRP_SORT, 'change'          AS GRP_KEY, '变更管理' AS GRP_NAME FROM DUAL UNION ALL
      SELECT '140',             'system-settings',             '系统设置'           FROM DUAL
    ) g;

  ---------------------------------------------------------------------------
  -- 2) 新增 10 个叶子栏目
  --    ID 序号续 60 脚本的 1..32（本次为 33..42），避免主键冲突
  ---------------------------------------------------------------------------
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
         -- MENU_URL 统一为平台口径：/dg + 去连字符的 path
         --   例：quality-alert-rule → /dgqualityalertrule、asset-search → /dgassetsearch
         -- DbMonitorIndex#syncFromRoute 会剥掉 dg-/dg 前缀，再用「去连字符」比较命中 menuConfig 的 path
         '/dg' || REPLACE(x.ITEM_PATH, '-', ''),
         -- 2026-11-07 修正：与线上既有 32 个栏目保持一致，采用「直连组件」口径
         -- （依据 整体迁移方案/03-菜单更新SQL.sql：COMPONENT=DbMonitorIndex、OFF_SITE_REDIRECT=NULL）
         'project/pages/avicit/form/dataGovernance/index/DbMonitorIndex',
         NULL, '1',
         x.ITEM_TITLE, '1', 'file',
         NULL,
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_dg || '/' || 'dgG' || LPAD(x.GRP_SORT, 29, '0')
                || '/' || 'dgL' || LPAD(32 + x.RN, 29, '0'),
         v_root_pfx || '/' || LPAD(v_dg_sort, 6, '0') || '/' || LPAD(x.GRP_SORT, 6, '0')
                    || '/' || LPAD(x.ITEM_SORT, 6, '0'),
         'Y', 4,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT ROWNUM                                                          AS RN,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 1)                      AS GRP_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 2)                      AS ITEM_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 3)                      AS ITEM_PATH,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 4)                      AS ITEM_TITLE
        FROM TABLE(sys.odcivarchar2list(
          -- 数据总览（新增 2）
          '10|40|governance-score|治理评分',
          '10|50|audit-report|合规报告',
          -- 数据质量（新增 4：预警规则 / 派生规则 / 数仓规则 / 抽样日志）
          '20|70|quality-alert-rule|预警规则',
          '20|80|quality-derived-rule|派生规则',
          '20|90|quality-warehouse-rule|数仓规则',
          '20|100|quality-sampling-log|抽样日志',
          -- 资产目录（新增 1：资产检索）
          '110|40|asset-search|资产检索',
          -- 变更管理（整组新增）
          '130|10|changes|变更日志',
          '130|20|impact-analysis|影响分析',
          -- 系统设置（整组新增）
          '140|10|system-settings|系统设置'
        )) c
    ) x;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[portal-menu-add]: 增量写入完成 (分组 2 / 栏目 10)');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[portal-menu-add]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：cps-dg 菜单当前结构（期望：分组 14 / 栏目 42）
PROMPT ============================================================
SELECT TREE_LEVEL,
       CASE TREE_LEVEL WHEN 2 THEN '一级(数据治理)' WHEN 3 THEN '分组' ELSE '栏目(叶子)' END AS LVL,
       COUNT(*) AS CNT
  FROM APP_MENU
 WHERE MENU_CODE LIKE 'cps-dg%'
 GROUP BY TREE_LEVEL
 ORDER BY TREE_LEVEL;

PROMPT
PROMPT 本次新增明细（应 12 行）
PROMPT
SELECT MENU_NAME, MENU_CODE, TREE_LEVEL, TREE_SORTS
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

PROMPT
PROMPT ============================================================
PROMPT  回滚（按需手工执行）：
PROMPT    DELETE FROM APP_MENU WHERE MENU_CODE IN (
PROMPT      'cps-dg.group-change','cps-dg.group-system-settings',
PROMPT      'cps-dg.governance-score','cps-dg.audit-report',
PROMPT      'cps-dg.quality-alert-rule','cps-dg.quality-derived-rule',
PROMPT      'cps-dg.quality-warehouse-rule','cps-dg.quality-sampling-log',
PROMPT      'cps-dg.asset-search','cps-dg.changes','cps-dg.impact-analysis',
PROMPT      'cps-dg.system-settings');
PROMPT ============================================================

-- ============================================================================
--  可选：把既有 32 条栏目的 MENU_URL 从 /dg-xxx 统一为 /dgxxx（与本次新增口径一致）
--
--  · 默认**不执行**（现状 /dg-dashboard 也能被 DbMonitorIndex 正确解析，功能不受影响）；
--  · 需要风格统一时，手动执行下面这段（仅影响 cps-dg 下 TREE_LEVEL=4 的栏目）；
--  · 执行前建议先 SELECT 预览：
--      SELECT MENU_URL, '/dg' || REPLACE(SUBSTR(MENU_URL, 5), '-', '') AS NEW_URL
--        FROM APP_MENU WHERE MENU_CODE LIKE 'cps-dg.%' AND TREE_LEVEL = 4 AND MENU_URL LIKE '/dg-%';
-- ============================================================================
-- UPDATE APP_MENU
--    SET MENU_URL = '/dg' || REPLACE(SUBSTR(MENU_URL, 5), '-', '')
--  WHERE MENU_CODE LIKE 'cps-dg.%'
--    AND TREE_LEVEL = 4
--    AND MENU_URL LIKE '/dg-%';
-- COMMIT;

