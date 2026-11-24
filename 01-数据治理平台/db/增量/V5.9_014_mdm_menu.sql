-- ============================================================================
--  V5.9_014_mdm_menu.sql
--  为主数据模块新增 4 个二级菜单（驾驶舱 / 记录 / 采集 / 分发）
--
--  ★ 为什么需要这个脚本
--    平台的一级/二级菜单由数据库表 CPS5ALL.APP_MENU 驱动，不是前端 menuConfig.js。
--    menuConfig.js 只负责「当前模块内部的路径→标题/图标映射」，
--    真正让菜单出现在左侧导航的，是 APP_MENU 里的记录。
--
--  ★ 结构参照现有的「主数据管理」叶子菜单（ID=dgL...18）
--    PARENT_ID    = dgG00000000000000000000000000060（主数据管理分组）
--    COMPONENT    = project/pages/avicit/form/dataGovernance/index/DbMonitorIndex
--                   —— 二级菜单共用同一个组件，具体页面由 MENU_URL 里的 path 决定
--    TREE_LEVEL=4、MENU_TYPE=1、IS_ROUTE=1、IS_HIDDEN=0、TREE_LEAF=Y
--    TREE_SORTS=000001/000005/000060/<6 位序号>
--
--  ★ 2026-11-24 补充：以下 5 个字段**必须与老菜单一致**，否则菜单列表会过滤掉它
--    SITE_TYPE='0'            （主站/子站维度）
--    CPS_MENU_STATUS='1'      （菜单状态：正常）
--    CPS_MENU_OPEN_MODE='mainframe'
--    MAIN_SITE='1'            （是否主站菜单，漏了这条菜单树不挂载）
--    MENU_ICON                （不填显示不出图标）
--    CREATED_BY / LAST_UPDATED_BY
--    最初漏填这些字段，导致插入成功但菜单管理页与左侧导航都看不到。
--
--  执行环境：docker oracletrae / PDB=XEPDB1 / schema=CPS5ALL
--  幂等：按 ID 先删后插
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 120
SET LINESIZE 200

ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  V_PARENT      VARCHAR2(64)  := 'dgG00000000000000000000000000060';
  V_TOP         VARCHAR2(64)  := '8a58a6d96c9d56f5016c9d69e815014a/dg0000000000000000000000000000/';
  V_BASE_SORT   VARCHAR2(100) := '000001/000005/000060/';
  V_COMPONENT   VARCHAR2(300) := 'project/pages/avicit/form/dataGovernance/index/DbMonitorIndex';
  TYPE T_MENU IS RECORD (
    id       VARCHAR2(64),
    code     VARCHAR2(100),
    name     VARCHAR2(100),
    url      VARCHAR2(100),
    icon     VARCHAR2(60),
    sort_no  NUMBER
  );
  TYPE T_MENUS IS TABLE OF T_MENU INDEX BY PLS_INTEGER;
  M T_MENUS;
  N NUMBER;
BEGIN
  M(1).id := 'dgL00000000000000000000000000019'; M(1).code := 'cps-dg.mdm-cockpit';
  M(1).name := '主数据驾驶舱'; M(1).url := '/dgmdmcockpit';
  M(1).icon := 'bar-chart'; M(1).sort_no := 20;

  M(2).id := 'dgL00000000000000000000000000020'; M(2).code := 'cps-dg.mdm-records';
  M(2).name := '主数据记录'; M(2).url := '/dgmdmrecords';
  M(2).icon := 'table'; M(2).sort_no := 30;

  M(3).id := 'dgL00000000000000000000000000021'; M(3).code := 'cps-dg.mdm-source-views';
  M(3).name := '数据采集'; M(3).url := '/dgmdmsourceviews';
  M(3).icon := 'import'; M(3).sort_no := 40;

  M(4).id := 'dgL00000000000000000000000000022'; M(4).code := 'cps-dg.mdm-distribution';
  M(4).name := '主数据分发'; M(4).url := '/dgmdmdistribution';
  M(4).icon := 'share-alt'; M(4).sort_no := 50;

  FOR i IN 1 .. M.COUNT LOOP
    DELETE FROM APP_MENU WHERE ID = M(i).id;

    INSERT INTO APP_MENU (
      ID, MENU_CODE, PARENT_ID, MENU_NAME, MENU_URL, COMPONENT, MENU_ICON,
      IS_ROUTE, IS_HIDDEN, MENU_TYPE, TREE_SORT, TREE_LEVEL,
      TREE_PATH, TREE_SORTS, TREE_LEAF, APP_ID, IS_KEEP_ALIVE,
      SITE_TYPE, CPS_MENU_STATUS, CPS_MENU_OPEN_MODE, MAIN_SITE,
      CREATED_BY, LAST_UPDATED_BY, CREATION_DATE, LAST_UPDATE_DATE, VERSION
    ) VALUES (
      M(i).id, M(i).code, V_PARENT, M(i).name, M(i).url, V_COMPONENT, M(i).icon,
      '1', '0', '1', M(i).sort_no, 4,
      V_TOP || V_PARENT || '/' || M(i).id,
      V_BASE_SORT || LPAD(M(i).sort_no, 6, '0'),
      'Y', '1', '1',
      '0', '1', 'mainframe', '1',
      '1', '1', SYSDATE, SYSDATE, 1
    );
    DBMS_OUTPUT.PUT_LINE('  + ' || M(i).name || ' (' || M(i).url || ')');
  END LOOP;

  SELECT COUNT(*) INTO N FROM APP_MENU WHERE PARENT_ID = V_PARENT;
  DBMS_OUTPUT.PUT_LINE('主数据管理下的菜单数: ' || N);
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：主数据管理分组下的全部菜单
PROMPT ============================================================
COL MENU_NAME FORMAT A18
COL MENU_URL FORMAT A24
COL MENU_ICON FORMAT A14
SELECT LPAD(TREE_SORT,4) AS SN, MENU_NAME, NVL(MENU_URL,'-') AS MENU_URL,
       NVL(IS_HIDDEN,'0') AS HID, NVL(SITE_TYPE,'(null)') AS SITE,
       NVL(CPS_MENU_STATUS,'(null)') AS ST, NVL(MENU_ICON,'(null)') AS MENU_ICON
  FROM APP_MENU
 WHERE PARENT_ID = 'dgG00000000000000000000000000060'
 ORDER BY TREE_SORT;

EXIT
