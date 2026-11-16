-- ============================================================================
--  V1.0_003_chatbi_menu.sql
--  门户菜单增量：在 root_portal 下新增一级「智能问数」(cps-cb)
--  层级与 62-post-restore-agent-menu.sql 完全同构（一级 L2 → 分组 L3 → 叶子 L4）
--
--    root_portal (LEVEL=1)
--      ├─ 数据治理 cps-dg   SORT=5
--      ├─ 成果共享 cps-rs   SORT=6
--      ├─ 智能体中心 cps-ac SORT=7
--      └─ 智能问数 cps-cb   SORT=8   ← 本次新增
--           ├─ 智能问数 business (L3)
--           │    ├─ chat        智能问数 (/cbchat)
--           │    └─ board       我的看板 (/cbboard)
--           └─ 运营管理 admin    (L3)
--                ├─ overview    平台概览   (/cboverview)
--                ├─ audit       问答审计   (/cbaudit)
--                ├─ metrics     指标字典   (/cbmetrics)
--                ├─ suggestions 预设问法   (/cbsuggestions)
--                └─ setting     系统设置   (/cbsetting)
--
--  执行前请复核 SORT=8 是否仍空闲：
--    SELECT TREE_SORT FROM CPS5ALL.APP_MENU
--     WHERE PARENT_ID='8a58a6d96c9d56f5016c9d69e815014a' ORDER BY 1;
--
--  幂等：先 DELETE cps-cb% 再全量插入（每次执行刷新为最新基线）。
--  回滚：DELETE FROM CPS5ALL.APP_MENU WHERE MENU_CODE LIKE 'cps-cb%'; COMMIT;
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 200

BEGIN
  EXECUTE IMMEDIATE 'ALTER SESSION SET CONTAINER = XEPDB1';
EXCEPTION
  WHEN OTHERS THEN NULL;
END;
/

ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_root     CONSTANT VARCHAR2(50) := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_cb       CONSTANT VARCHAR2(50) := 'cb0000000000000000000000000000';    -- 一级「智能问数」
  v_root_pfx CONSTANT VARCHAR2(20) := '000001';
  v_cb_sort  CONSTANT NUMBER       := 8;                                    -- 紧随智能体中心(7)
BEGIN
  -- 1) 幂等清理
  DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-cb%';

  -- 2) 一级菜单
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  ) VALUES (
    v_cb, SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
    1, 'cps-cb', v_root, NULL, NULL, NULL, '1',
    '智能问数', '1', 'folder', NULL, v_cb_sort, 'ORG_ROOT',
    '1', '0', NULL, 0, v_root || '/' || v_cb, v_root_pfx || '/' || LPAD(v_cb_sort, 6, '0'),
    'N', 2,
    '1', 'mainframe', '1', '0', '0',
    '0', NULL, '0', NULL, '1');

  -- 3) 两个分组
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'cbG' || LPAD(g.GRP_SORT, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-cb.' || g.GRP_KEY, v_cb, NULL, NULL, NULL, '1',
         g.GRP_NAME, '1', 'data', NULL, g.GRP_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_cb || '/' || 'cbG' || LPAD(g.GRP_SORT, 29, '0'),
         v_root_pfx || '/' || LPAD(v_cb_sort, 6, '0') || '/' || LPAD(g.GRP_SORT, 6, '0'),
         'N', 3,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT '10' AS GRP_SORT, 'business' AS GRP_KEY, '智能问数' AS GRP_NAME FROM DUAL UNION ALL
      SELECT '20',             'admin',                '运营管理'              FROM DUAL
    ) g;

  -- 4) 7 个叶子（直连组件）
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'cbL' || LPAD(x.SEQ, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-cb.' || x.ITEM_PATH, 'cbG' || LPAD(x.GRP_SORT, 29, '0'),
         '/cb' || REPLACE(x.ITEM_PATH, '-', ''),
         'project/pages/avicit/form/chatbi/index/ChatBiIndex',
         NULL, '1',
         x.ITEM_TITLE, '1', 'file',
         NULL,
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_cb || '/' || 'cbG' || LPAD(x.GRP_SORT, 29, '0')
                || '/' || 'cbL' || LPAD(x.SEQ, 29, '0'),
         v_root_pfx || '/' || LPAD(v_cb_sort, 6, '0') || '/' || LPAD(x.GRP_SORT, 6, '0')
                    || '/' || LPAD(x.ITEM_SORT, 6, '0'),
         'Y', 4,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT ROWNUM AS SEQ,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 1) AS GRP_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 2) AS ITEM_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 3) AS ITEM_PATH,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 4) AS ITEM_TITLE
        FROM TABLE(sys.odcivarchar2list(
          '10|10|chat|智能问数',
          '10|20|board|我的看板',
          '20|10|overview|平台概览',
          '20|20|audit|问答审计',
          '20|30|metrics|指标字典',
          '20|40|suggestions|预设问法',
          '20|50|setting|系统设置'
        )) c
    ) x;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[chatbi-menu]: cps-cb 写入完成 (一级 1 / 分组 2 / 叶子 7)');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[chatbi-menu]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检1：一级并列（期望含 智能问数 SORT=8 LEVEL=2）
PROMPT ============================================================
SELECT TREE_SORT, MENU_NAME, MENU_CODE, TREE_LEVEL, TREE_LEAF
  FROM CPS5ALL.APP_MENU
 WHERE PARENT_ID = '8a58a6d96c9d56f5016c9d69e815014a'
 ORDER BY TREE_SORT;

PROMPT
PROMPT ============================================================
PROMPT  自检2：cps-cb 明细（期望 1 + 2 + 7）
PROMPT ============================================================
SELECT TREE_LEVEL, COUNT(*) AS CNT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-cb%'
 GROUP BY TREE_LEVEL ORDER BY 1;

PROMPT
PROMPT ============================================================
PROMPT  自检3：叶子字段合规（期望 0 行）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, MENU_URL, COMPONENT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-cb.%' AND TREE_LEVEL = 4
   AND (MENU_URL IS NULL
        OR COMPONENT <> 'project/pages/avicit/form/chatbi/index/ChatBiIndex'
        OR APP_ID <> '1' OR CPS_MENU_OPEN_MODE <> 'mainframe'
        OR MICRO_APP_ID IS NOT NULL OR OFF_SITE_REDIRECT IS NOT NULL);

PROMPT
PROMPT ============================================================
PROMPT  自检4：分组字段合规（期望 0 行）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-cb.%' AND TREE_LEVEL = 3
   AND (MENU_URL IS NOT NULL OR COMPONENT IS NOT NULL OR TREE_LEAF <> 'N');

EXIT
