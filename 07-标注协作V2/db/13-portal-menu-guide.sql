-- ============================================================================
--  13-portal-menu-guide.sql
--  门户菜单增量：在「标注协作 V2」(cps-an2) →「工作台」(work) 下新增子菜单
--  「使用手册」(cps-an2.guide) → /dpguide（平台使用手册、角色指引与常用 SOP）
--
--  前置：
--    · 已执行 11-portal-menu-dp.sql 或 12-portal-menu-switch.sql（cps-an2 已存在）
--    · 新环境直接执行最新 11-portal-menu-dp.sql 已包含本叶子；本脚本可重复执行
--  执行：
--    docker exec -e NLS_LANG=AMERICAN_AMERICA.AL32UTF8 oracletrae \
--      sqlplus -S -L CPS5ALL/CPS5ALL@//localhost:1521/XEPDB1 @/tmp/13-portal-menu-guide.sql
--  幂等：先按 MENU_CODE / ID 删除再插入，重复执行结果一致
--  回滚：DELETE FROM APP_MENU WHERE MENU_CODE = 'cps-an2.guide'; COMMIT;
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 220

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_root     CONSTANT VARCHAR2(50)  := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_dp       CONSTANT VARCHAR2(50)  := 'dp0000000000000000000000000000';    -- 一级「标注协作 V2」
  v_work     CONSTANT VARCHAR2(50)  := 'dpG' || LPAD('10', 29, '0');       -- 二级「工作台」
  v_leaf     CONSTANT VARCHAR2(50)  := 'dpL' || LPAD('15', 29, '0');       -- 第 15 个叶子
  v_root_pfx CONSTANT VARCHAR2(20)  := '000001';
  v_dp_sort  CONSTANT NUMBER        := 11;
  v_grp_sort CONSTANT NUMBER        := 10;
  v_item_sort CONSTANT NUMBER       := 40;
  v_comp     CONSTANT VARCHAR2(200) := 'project/pages/avicit/form/dataproduct/index/DataProductIndex';
  v_cnt      NUMBER;
BEGIN
  SELECT COUNT(1) INTO v_cnt FROM APP_MENU WHERE ID = v_work AND MENU_CODE = 'cps-an2.work';
  IF v_cnt = 0 THEN
    RAISE_APPLICATION_ERROR(-20001, '未找到工作台分组 cps-an2.work（dpG...010），请先执行 11-portal-menu-dp.sql');
  END IF;

  DELETE FROM APP_MENU WHERE MENU_CODE = 'cps-an2.guide' OR ID = v_leaf;

  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  ) VALUES (
    v_leaf, SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
    1, 'cps-an2.guide', v_work, '/dpguide', v_comp, NULL, '1',
    '使用手册', '1', 'file-text', NULL, v_item_sort, 'ORG_ROOT',
    '1', '0', NULL, 0,
    v_root || '/' || v_dp || '/' || v_work || '/' || v_leaf,
    v_root_pfx || '/' || LPAD(v_dp_sort, 6, '0') || '/' || LPAD(v_grp_sort, 6, '0')
      || '/' || LPAD(v_item_sort, 6, '0'),
    'Y', 4,
    '1', 'mainframe', '1', '0', '0',
    '0', NULL, '0', NULL, '1'
  );

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[dp-menu-guide]: 使用手册子菜单 cps-an2.guide (/dpguide) 写入完成');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[dp-menu-guide]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  自检1：工作台分组下叶子（应为 4 行：我的任务/标注工作台/我的积分/使用手册）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, MENU_URL, TREE_SORT, TREE_LEAF, IS_HIDDEN
  FROM CPS5ALL.APP_MENU
 WHERE PARENT_ID = 'dpG' || LPAD('10', 29, '0')
 ORDER BY TREE_SORT;

PROMPT ============================================================
PROMPT  自检2：cps-an2 菜单总数（应为 20 行；使用手册字段异常应 0 行）
PROMPT ============================================================
SELECT COUNT(*) AS CPS_AN2_CNT FROM CPS5ALL.APP_MENU WHERE MENU_CODE LIKE 'cps-an2%';

SELECT MENU_CODE, MENU_NAME
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE = 'cps-an2.guide'
   AND (MENU_URL <> '/dpguide' OR COMPONENT <> 'project/pages/avicit/form/dataproduct/index/DataProductIndex'
        OR APP_ID <> '1' OR CPS_MENU_OPEN_MODE <> 'mainframe' OR MICRO_APP_ID IS NOT NULL
        OR OFF_SITE_REDIRECT IS NOT NULL OR IS_HIDDEN <> '0' OR TREE_LEAF <> 'Y');
