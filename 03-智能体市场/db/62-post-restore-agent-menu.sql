-- ============================================================================
--  62-post-restore-agent-menu.sql
--  门户菜单增量：在 root_portal 下、与「数据治理」(cps-dg)「成果共享」(cps-rs) 同级
--  新增一级菜单「智能体中心」(cps-ac)，挂 2 个分组 + 2 个叶子栏目。
--
--  层级（照抄成果共享 61 的三级结构：一级 → 分组 → 叶子 LEVEL=4）：
--    root_portal (LEVEL=1)
--      ├─ 数据治理 cps-dg   (LEVEL=2, SORT=5)
--      ├─ 成果共享 cps-rs   (LEVEL=2, SORT=6)
--      └─ 智能体中心 cps-ac (LEVEL=2, SORT=7)   ← 本次新增
--           ├─ 智能体市场 business (LEVEL=3, 分组)
--           │     └─ agent-market 智能体市场 (LEVEL=4, 叶子, platform=business)
--           └─ 我的智能体 admin    (LEVEL=3, 分组)
--                 └─ my-agents 我的智能体 (LEVEL=4, 叶子, platform=admin)
--
--  依据（照抄 整体迁移方案/03-菜单更新SQL.sql 的「iframe → 直连」定稿 + 60/61 三级结构）：
--    · root_portal 下 TREE_SORT 已占用 2/4/5/6/30/80/80/90/100 → 7 空闲
--    · 分组节点：MENU_URL / COMPONENT 均 NULL、TREE_LEAF='N'
--    · 叶子承载（直连，同 DG/RS）：
--        COMPONENT='project/pages/avicit/form/agentMarket/index/AgentMarketIndex'
--        + OFF_SITE_REDIRECT=NULL + MENU_URL='/ac<去连字符path>'（/acagentmarket、/acmyagents）
--      （path 与前端 agentMarket/config/menuConfig.js 的 adminMenuGroups/businessMenuGroups 一一对应）
--    · APP_ID 必须 = 门户 appid 1
--
--  ★ SQL*Plus 陷阱：URL 里的 & 会被当作替换变量 → 必须 SET DEFINE OFF
--  幂等：无条件先删后插 cps-ac% 基线（覆盖旧 iframe / 旧两级 / 旧直连，每次执行刷新为最新）；
--        同时幂等清理旧版误插的「数据治理下分组」
--        （cps-dg.agent-center / cps-dg.agent-market / cps-dg.my-agents）。
--  回滚：DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-ac%';
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 200

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_root      CONSTANT VARCHAR2(50) := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_ac        CONSTANT VARCHAR2(50) := 'ac0000000000000000000000000000';    -- 一级「智能体中心」
  v_root_pfx  CONSTANT VARCHAR2(20) := '000001';
  v_ac_sort   CONSTANT NUMBER       := 7;                                    -- 紧随成果共享(6)
BEGIN
  -- 0) 幂等清理旧版误插的「数据治理下分组」结构
  DELETE FROM APP_MENU
   WHERE MENU_CODE IN ('cps-dg.agent-center', 'cps-dg.agent-market', 'cps-dg.my-agents');

  -- 1) 无条件清理 cps-ac 旧菜单（覆盖旧 iframe / 旧两级 / 旧直连，保证每次执行刷新为最新基线）
  DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-ac%';

  -- 3) 一级菜单「智能体中心」（TREE_LEVEL=2，分组节点无 URL）
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  ) VALUES (
    v_ac, SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
    1, 'cps-ac', v_root, NULL, NULL, NULL, '1',
    '智能体中心', '1', 'folder', NULL, v_ac_sort, 'ORG_ROOT',
    '1', '0', NULL, 0, v_root || '/' || v_ac, v_root_pfx || '/' || LPAD(v_ac_sort, 6, '0'),
    'N', 2,
    '1', 'mainframe', '1', '0', '0',
    '0', NULL, '0', NULL, '1');

  -- 4) 二级分组：业务端「智能体市场」+ 管理端「我的智能体」
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'acG' || LPAD(g.GRP_SORT, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-ac.' || g.GRP_KEY, v_ac, NULL, NULL, NULL, '1',
         g.GRP_NAME, '1', 'data', NULL, g.GRP_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_ac || '/' || 'acG' || LPAD(g.GRP_SORT, 29, '0'),
         v_root_pfx || '/' || LPAD(v_ac_sort, 6, '0') || '/' || LPAD(g.GRP_SORT, 6, '0'),
         'N', 3,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT '10' AS GRP_SORT, 'business' AS GRP_KEY, '智能体市场' AS GRP_NAME FROM DUAL UNION ALL
      SELECT '20',             'admin',                '我的智能体'              FROM DUAL
    ) g;

  -- 5) 2 个叶子栏目（直连组件，同 DG/RS：AgentMarketIndex 按 MENU_URL 反解端别）
  --    GRP_SORT|ITEM_SORT|ITEM_PATH|ITEM_TITLE|PLATFORM（PLATFORM 仅作端别标注，不再下发）
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'acL' || LPAD(x.SEQ, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-ac.' || x.ITEM_PATH, 'acG' || LPAD(x.GRP_SORT, 29, '0'),
         '/ac' || REPLACE(x.ITEM_PATH, '-', ''),
         'project/pages/avicit/form/agentMarket/index/AgentMarketIndex',
         NULL, '1',
         x.ITEM_TITLE, '1', 'file',
         NULL,
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_ac || '/' || 'acG' || LPAD(x.GRP_SORT, 29, '0')
                || '/' || 'acL' || LPAD(x.SEQ, 29, '0'),
         v_root_pfx || '/' || LPAD(v_ac_sort, 6, '0') || '/' || LPAD(x.GRP_SORT, 6, '0')
                    || '/' || LPAD(x.ITEM_SORT, 6, '0'),
         'Y', 4,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT ROWNUM                                              AS SEQ,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 1)         AS GRP_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 2)         AS ITEM_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 3)         AS ITEM_PATH,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 4)         AS ITEM_TITLE,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 5)         AS ITEM_PLATFORM
        FROM TABLE(sys.odcivarchar2list(
          -- 业务端：智能体市场
          '10|10|agent-market|智能体市场|business',
          -- 管理端：我的智能体
          '20|10|my-agents|我的智能体|admin'
        )) c
    ) x;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[agent-menu]: 「智能体中心」(cps-ac) 写入完成 (一级 1 / 分组 2 / 栏目 2)');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[agent-menu]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检1：一级菜单并列（期望含 智能体中心 SORT=7 LEVEL=2）
PROMPT ============================================================
SELECT TREE_SORT, MENU_NAME, MENU_CODE, TREE_LEVEL, TREE_LEAF
  FROM CPS5ALL.APP_MENU
 WHERE PARENT_ID = '8a58a6d96c9d56f5016c9d69e815014a'
 ORDER BY TREE_SORT;

PROMPT
PROMPT ============================================================
PROMPT  自检2：cps-ac 明细（期望 1 一级 + 2 分组 + 2 叶子）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, TREE_LEVEL, TREE_SORT, OFF_SITE_REDIRECT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-ac%'
 ORDER BY TREE_LEVEL, TREE_SORT;

PROMPT
PROMPT ============================================================
PROMPT  自检3：叶子字段合规（期望 0 行异常）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, MENU_URL, COMPONENT, APP_ID, CPS_MENU_OPEN_MODE, MICRO_APP_ID
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-ac.%' AND TREE_LEVEL = 4
   AND (MENU_URL IS NULL OR COMPONENT IS NULL OR APP_ID <> '1'
        OR CPS_MENU_OPEN_MODE <> 'mainframe' OR MICRO_APP_ID IS NOT NULL
        OR OFF_SITE_REDIRECT IS NOT NULL
        OR COMPONENT <> 'project/pages/avicit/form/agentMarket/index/AgentMarketIndex');

PROMPT
PROMPT ============================================================
PROMPT  自检4：分组节点字段合规（期望 0 行异常）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, MENU_URL, COMPONENT, TREE_LEAF
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-ac.%' AND TREE_LEVEL = 3
   AND (MENU_URL IS NOT NULL OR COMPONENT IS NOT NULL OR TREE_LEAF <> 'N');

EXIT
