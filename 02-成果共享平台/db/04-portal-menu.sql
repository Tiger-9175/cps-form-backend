-- ============================================================================
--  04-portal-menu.sql
--  门户菜单种子：在 root_portal 下、与「个人事务」同级新增一级菜单「成果共享」
--               (cps-rs)，并挂业务端「成果共享」+ 管理端「成果管理」两组共 8 个栏目。
--
--  依据（照抄 docker/oracle/init/60-post-restore-portal-menu.sql 的实测组合）：
--    1) 菜单表 = CPS5ALL.APP_MENU；根节点 root_portal = 8a58a6d96c9d56f5016c9d69e815014a
--    2) TREE_SORT=6（实测 root_portal 下已占用 2/4/5/30/80/80/90/100，6 空闲）
--    3) 分组节点：MENU_URL / COMPONENT 均 NULL、TREE_LEAF='N'
--    4) 叶子标准组合：MENU_URL='/rs-<path>'(必须非空) +
--       COMPONENT='platform/pages/iframe/SysIframePage' +
--       OFF_SITE_REDIRECT='http://localhost:9529/result-center?platform=<p>&menu=<path>&embed=1'
--       + APP_ID='1'(★写子应用 id 会走 wujie 分支覆盖门户菜单) + CPS_MENU_OPEN_MODE='mainframe'
--       + MICRO_APP_ID=NULL + SITE_TYPE='0' + MAIN_SITE='1'
--    5) 菜单项取自 PRD §6.1：只挂未 hidden 的栏目；成果详情/新增编辑/附件预览/附件管理
--       为壳内抽屉（无独立 menu path），不挂门户菜单。
--
--  执行身份：**sysdba**（跨 schema 写 CPS5ALL）
--      docker exec -e NLS_LANG=AMERICAN_AMERICA.AL32UTF8 oracletrae \
--             sqlplus -S "/ as sysdba" "@/tmp/04.sql"
--
--  幂等：以 MENU_CODE='cps-rs' 为守卫，已存在则整体跳过。
--  回滚：DELETE FROM CPS5ALL.APP_MENU WHERE MENU_CODE LIKE 'cps-rs%';
--  ★ SQL*Plus 陷阱：URL 里的 & 会被当替换变量 → 必须 SET DEFINE OFF
--  ★ PROMPT 行尾不能写 '-'
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 500
SET LINESIZE 300

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_cnt      NUMBER;
  v_root     CONSTANT VARCHAR2(50) := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_rs       CONSTANT VARCHAR2(50) := 'rs0000000000000000000000000000';    -- 一级「成果共享」
  v_root_pfx CONSTANT VARCHAR2(20) := '000001';
  v_rs_sort  CONSTANT NUMBER       := 6;                                    -- 紧随数据治理(5)
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM APP_MENU WHERE MENU_CODE = 'cps-rs';
  IF v_cnt > 0 THEN
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-portal-menu]: 已存在 cps-rs 菜单，本次跳过（幂等）');
    RETURN;
  END IF;

  ---------------------------------------------------------------------------
  -- 1) 一级菜单「成果共享」（与「个人事务」同级，TREE_LEVEL=2，分组节点无 URL）
  ---------------------------------------------------------------------------
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  ) VALUES (
    v_rs, SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
    1, 'cps-rs', v_root, NULL, NULL, NULL, '1',
    '科研成果', '1', 'folder', NULL, v_rs_sort, 'ORG_ROOT',
    '1', '0', NULL, 0, v_root || '/' || v_rs, v_root_pfx || '/' || LPAD(v_rs_sort, 6, '0'),
    'N', 2,
    '1', 'mainframe', '1', '0', '0',
    '0', NULL, '0', NULL, '1');

  ---------------------------------------------------------------------------
  -- 2) 二级分组：业务端「成果共享」+ 管理端「成果管理」
  ---------------------------------------------------------------------------
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'rsG' || LPAD(g.GRP_SORT, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-rs.' || g.GRP_KEY, v_rs, NULL, NULL, NULL, '1',
         g.GRP_NAME, '1', 'data', NULL, g.GRP_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_rs || '/' || 'rsG' || LPAD(g.GRP_SORT, 29, '0'),
         v_root_pfx || '/' || LPAD(v_rs_sort, 6, '0') || '/' || LPAD(g.GRP_SORT, 6, '0'),
         'N', 3,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT '10' AS GRP_SORT, 'business' AS GRP_KEY, '成果查询' AS GRP_NAME FROM DUAL UNION ALL
      SELECT '20',             'admin',                '成果配置'              FROM DUAL
    ) g;

  ---------------------------------------------------------------------------
  -- 3) 八个叶子栏目（iframe 打开成果平台前端 :9529）
  --    GRP_SORT|ITEM_SORT|ITEM_PATH|ITEM_TITLE|PLATFORM
  ---------------------------------------------------------------------------
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'rsL' || LPAD(x.SEQ, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-rs.' || x.ITEM_PATH, 'rsG' || LPAD(x.GRP_SORT, 29, '0'),
         '/rs-' || x.ITEM_PATH,
         'platform/pages/iframe/SysIframePage',
         NULL, '1',
         x.ITEM_TITLE, '1', 'file',
         'http://localhost:9529/result-center?platform=' || x.ITEM_PLATFORM
             || '&menu=' || x.ITEM_PATH || '&embed=1',
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_rs || '/' || 'rsG' || LPAD(x.GRP_SORT, 29, '0')
                || '/' || 'rsL' || LPAD(x.SEQ, 29, '0'),
         v_root_pfx || '/' || LPAD(v_rs_sort, 6, '0') || '/' || LPAD(x.GRP_SORT, 6, '0')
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
          -- 业务端：科研成果
          '10|10|result-home|成果概览|business',
          '10|20|result-list|成果查询|business',
          -- 管理端：成果配置
          '20|10|admin-cockpit|运行看板|admin',
          '20|20|admin-category|分类配置|admin',
          '20|30|admin-field|字段配置|admin',
          '20|40|admin-result|成果维护|admin',
          '20|50|admin-dict|字典管理|admin',
          '20|60|admin-log|操作日志|admin'
        )) c
    ) x;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-portal-menu]: 「成果共享」(cps-rs) 写入完成 (一级 1 / 分组 2 / 栏目 6)');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-portal-menu]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检1：本次写入结果（期望 一级=1 / 分组=2 / 栏目=6，合计 9）
PROMPT ============================================================
SELECT TREE_LEVEL,
       CASE TREE_LEVEL WHEN 2 THEN '一级(成果共享)' WHEN 3 THEN '分组' ELSE '栏目(叶子)' END AS LVL,
       COUNT(*) AS CNT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-rs%'
 GROUP BY TREE_LEVEL ORDER BY TREE_LEVEL;

PROMPT
PROMPT ==== 一级菜单与「个人事务 / 数据治理」并列（同父节点 root_portal）====
SELECT TREE_SORT, MENU_NAME, MENU_CODE, TREE_LEAF, TREE_LEVEL
  FROM CPS5ALL.APP_MENU
 WHERE PARENT_ID = '8a58a6d96c9d56f5016c9d69e815014a'
 ORDER BY TREE_SORT;

PROMPT
PROMPT ==== 叶子唯一性校验（期望 6 = 6 = 6，无重复）====
SELECT COUNT(*) AS LEAF_CNT,
       COUNT(DISTINCT MENU_URL) AS DISTINCT_URL,
       COUNT(DISTINCT OFF_SITE_REDIRECT) AS DISTINCT_REDIRECT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-rs.%' AND TREE_LEVEL = 4;

PROMPT
PROMPT ==== 叶子字段合规校验（期望 0 行异常）====
SELECT MENU_CODE, MENU_NAME, MENU_URL, COMPONENT, APP_ID, CPS_MENU_OPEN_MODE, MICRO_APP_ID
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-rs.%' AND TREE_LEVEL = 4
   AND (MENU_URL IS NULL OR COMPONENT IS NULL OR APP_ID <> '1'
        OR CPS_MENU_OPEN_MODE <> 'mainframe' OR MICRO_APP_ID IS NOT NULL
        OR OFF_SITE_REDIRECT NOT LIKE 'http://localhost:9529/result-center?%&embed=1');

PROMPT
PROMPT ==== TREE_SORT 撞号校验（期望 0 行：cps-rs 与既有一级节点不撞号）====
SELECT a.TREE_SORT, a.MENU_NAME, a.MENU_CODE
  FROM CPS5ALL.APP_MENU a
 WHERE a.PARENT_ID = '8a58a6d96c9d56f5016c9d69e815014a'
   AND EXISTS (SELECT 1 FROM CPS5ALL.APP_MENU b
                WHERE b.PARENT_ID = a.PARENT_ID
                  AND b.TREE_SORT  = a.TREE_SORT
                  AND b.ID        <> a.ID
                  AND (a.MENU_CODE LIKE 'cps-rs%' OR b.MENU_CODE LIKE 'cps-rs%'));

PROMPT
PROMPT ==== 全部叶子明细（业务端 platform=business / 管理端 platform=admin）====
SELECT MENU_NAME, MENU_URL, OFF_SITE_REDIRECT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-rs.%' AND TREE_LEVEL = 4
 ORDER BY TREE_SORTS;

EXIT
