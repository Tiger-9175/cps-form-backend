-- ============================================================================
--  V5.9_015_lineage_standard_menu.sql
--  为「血缘与关系」「数据标准」两个分组补齐核心子菜单（方案B）
--
--  ★ 背景
--    平台菜单由 CPS5ALL.APP_MENU 驱动，不是前端 menuConfig.js。
--    这两个分组前端组件已注册完毕（8 个 Container + 2 个 View，
--    DbMonitorIndex.vue 的 COMPONENT_MAP 已映射），但 APP_MENU 里：
--      血缘与关系（dgG...70）：0 个子菜单 —— 空壳
--      数据标准  （dgG...80）：3 个（业务术语/数据元/参考数据），
--                                缺 标准管理 / 标准应用 / 指标数据管理
--    原因：前端做了模块重构（血缘 7 视图合并为 2 个 Container），
--    改了 menuConfig.js 与组件注册，但漏了菜单注册 SQL。
--
--  ★ 方案B（核心注册）
--    血缘与关系：血缘分析 + 关系管理（注释明确"7 个菜单视图合并为 2 个 Container"）
--    数据标准：标准管理 + 标准应用 + 指标数据管理
--    变更日志 / 影响分析 已在「变更管理」分组（dgG...130）注册，不重复。
--
--  ★ 结构参照主数据管理（V5.9_014）
--    COMPONENT = project/pages/avicit/form/dataGovernance/index/DbMonitorIndex
--    子菜单共用该容器，具体页面由 MENU_URL 的 path 决定
--    TREE_LEVEL=4 / MENU_TYPE=1 / IS_ROUTE=1 / IS_HIDDEN=0 / TREE_LEAF=Y
--    SITE_TYPE='0' / CPS_MENU_STATUS='1' / CPS_MENU_OPEN_MODE='mainframe'
--    MAIN_SITE='1'（缺任何一个，菜单树不挂载 —— 此前的教训）
--
--  幂等：按 ID 先删后插
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 120
SET LINESIZE 200

ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  V_COMPONENT   VARCHAR2(300) := 'project/pages/avicit/form/dataGovernance/index/DbMonitorIndex';
  V_TOP         VARCHAR2(200) := '8a58a6d96c9d56f5016c9d69e815014a/dg0000000000000000000000000000/';
  TYPE T_MENU IS RECORD (
    id       VARCHAR2(64),
    code     VARCHAR2(100),
    name     VARCHAR2(100),
    url      VARCHAR2(100),
    icon     VARCHAR2(60),
    sort_no  NUMBER,
    parent   VARCHAR2(64),
    sorts    VARCHAR2(100)
  );
  TYPE T_MENUS IS TABLE OF T_MENU INDEX BY PLS_INTEGER;
  M T_MENUS;
  N NUMBER;
BEGIN
  -- ===== 血缘与关系（dgG...70）=====
  M(1).id := 'dgL00000000000000000000000000047'; M(1).code := 'cps-dg.lineage-analysis';
  M(1).name := '血缘分析'; M(1).url := '/dglineageanalysis'; M(1).icon := 'apartment';
  M(1).sort_no := 10; M(1).parent := 'dgG00000000000000000000000000070';
  M(1).sorts := '000001/000005/000070/';

  M(2).id := 'dgL00000000000000000000000000048'; M(2).code := 'cps-dg.relation-manage';
  M(2).name := '关系管理'; M(2).url := '/dgrelationmanage'; M(2).icon := 'share-alt';
  M(2).sort_no := 20; M(2).parent := 'dgG00000000000000000000000000070';
  M(2).sorts := '000001/000005/000070/';

  -- ===== 数据标准（dgG...80）=====
  M(3).id := 'dgL00000000000000000000000000049'; M(3).code := 'cps-dg.standard-manage';
  M(3).name := '标准管理'; M(3).url := '/dgstandardmanage'; M(3).icon := 'book';
  M(3).sort_no := 10; M(3).parent := 'dgG00000000000000000000000000080';
  M(3).sorts := '000001/000005/000080/';

  M(4).id := 'dgL00000000000000000000000000050'; M(4).code := 'cps-dg.standard-apply';
  M(4).name := '标准应用'; M(4).url := '/dgstandardapply'; M(4).icon := 'check-square';
  M(4).sort_no := 20; M(4).parent := 'dgG00000000000000000000000000080';
  M(4).sorts := '000001/000005/000080/';

  M(5).id := 'dgL00000000000000000000000000051'; M(5).code := 'cps-dg.indicator-management';
  M(5).name := '指标数据管理'; M(5).url := '/dgindicatormanagement'; M(5).icon := 'line-chart';
  M(5).sort_no := 60; M(5).parent := 'dgG00000000000000000000000000080';
  M(5).sorts := '000001/000005/000080/';

  FOR i IN 1 .. M.COUNT LOOP
    DELETE FROM APP_MENU WHERE ID = M(i).id;

    INSERT INTO APP_MENU (
      ID, MENU_CODE, PARENT_ID, MENU_NAME, MENU_URL, COMPONENT, MENU_ICON,
      IS_ROUTE, IS_HIDDEN, MENU_TYPE, TREE_SORT, TREE_LEVEL,
      TREE_PATH, TREE_SORTS, TREE_LEAF, APP_ID, IS_KEEP_ALIVE,
      SITE_TYPE, CPS_MENU_STATUS, CPS_MENU_OPEN_MODE, MAIN_SITE,
      CREATED_BY, LAST_UPDATED_BY, CREATION_DATE, LAST_UPDATE_DATE, VERSION
    ) VALUES (
      M(i).id, M(i).code, M(i).parent, M(i).name, M(i).url, V_COMPONENT, M(i).icon,
      '1', '0', '1', M(i).sort_no, 4,
      V_TOP || M(i).parent || '/' || M(i).id,
      M(i).sorts || LPAD(M(i).sort_no, 6, '0'),
      'Y', '1', '1',
      '0', '1', 'mainframe', '1',
      '1', '1', SYSDATE, SYSDATE, 1
    );
    DBMS_OUTPUT.PUT_LINE('  + ' || M(i).name || ' (' || M(i).url || ') → ' || M(i).parent);
  END LOOP;

  SELECT COUNT(*) INTO N FROM APP_MENU WHERE PARENT_ID = 'dgG00000000000000000000000000070';
  DBMS_OUTPUT.PUT_LINE('血缘与关系子菜单数: ' || N);
  SELECT COUNT(*) INTO N FROM APP_MENU WHERE PARENT_ID = 'dgG00000000000000000000000000080';
  DBMS_OUTPUT.PUT_LINE('数据标准子菜单数: ' || N);
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：血缘与关系 子菜单
PROMPT ============================================================
COL MENU_NAME FORMAT A18
COL MENU_URL FORMAT A24
SELECT LPAD(TREE_SORT,4) AS SN, MENU_NAME, NVL(MENU_URL,'-') AS MENU_URL,
       NVL(IS_HIDDEN,'0') AS HID, NVL(SITE_TYPE,'(null)') AS SITE,
       NVL(CPS_MENU_STATUS,'(null)') AS ST, NVL(MAIN_SITE,'(null)') AS MS
  FROM APP_MENU WHERE PARENT_ID = 'dgG00000000000000000000000000070'
 ORDER BY TREE_SORT;

PROMPT
PROMPT ============================================================
PROMPT  自检：数据标准 子菜单
PROMPT ============================================================
SELECT LPAD(TREE_SORT,4) AS SN, MENU_NAME, NVL(MENU_URL,'-') AS MENU_URL,
       NVL(IS_HIDDEN,'0') AS HID, NVL(SITE_TYPE,'(null)') AS SITE,
       NVL(CPS_MENU_STATUS,'(null)') AS ST, NVL(MAIN_SITE,'(null)') AS MS
  FROM APP_MENU WHERE PARENT_ID = 'dgG00000000000000000000000000080'
 ORDER BY TREE_SORT;

EXIT
