-- ============================================================================
--  V1.5_001_result_portal_menu.sql
--  成果共享平台 · 门户左侧菜单补充（驾驶舱 / 操作日志）
--
--  ★ 执行身份：CPS5ALL（门户平台 schema），不是 LCQD！
--    sqlplus CPS5ALL/CPS5ALL@//host:1521/XEPDB1 @V1.5_001_result_portal_menu.sql
--
--  背景：
--    门户是「嵌入模式」，模块自带侧栏被隐藏，左侧导航完全由 APP_MENU 驱动。
--    成果共享的管理端在前端 menuConfig 里有 5 项，但库里只有 4 项
--    （种类维护/字段配置/成果维护/字典管理），缺「驾驶舱」和「操作日志」，
--    导致管理端默认落在驾驶舱后切走就回不去，操作日志更是无法进入。
--
--  做法：
--    以 cps-rs.admin-category 为模板克隆整行（保留 APP_ID / ORG_IDENTITY /
--    IS_ROUTE / MENU_TYPE / CPS_MENU_OPEN_MODE 等平台字段），
--    只覆盖 ID / 编码 / 名称 / URL / 排序 与树结构字段。
--
--  幂等：按 MENU_CODE 判断，已存在则跳过。
--
--  回滚：
--    DELETE FROM APP_MENU
--     WHERE MENU_CODE IN ('cps-rs.admin-cockpit','cps-rs.admin-log');
--    COMMIT;
-- ============================================================================
SET SERVEROUTPUT ON SIZE UNLIMITED
SET DEFINE OFF
SET FEEDBACK OFF

DECLARE
  v_cnt  NUMBER;
  v_row  APP_MENU%ROWTYPE;

  -- 树路径前缀（取自现有管理端节点的公共部分）
  c_path  CONSTANT VARCHAR2(200) :=
    '8a58a6d96c9d56f5016c9d69e815014a/rs0000000000000000000000000000/rsG000000000000000000000000000020/';
  c_sorts CONSTANT VARCHAR2(100) := '000001/000006/000020/';

  PROCEDURE add_leaf(p_id   VARCHAR2,
                     p_code VARCHAR2,
                     p_name VARCHAR2,
                     p_url  VARCHAR2,
                     p_sort NUMBER) IS
  BEGIN
    SELECT COUNT(*) INTO v_cnt FROM APP_MENU WHERE MENU_CODE = p_code;
    IF v_cnt > 0 THEN
      DBMS_OUTPUT.PUT_LINE('已存在，跳过: ' || p_code);
      RETURN;
    END IF;

    SELECT * INTO v_row FROM APP_MENU WHERE MENU_CODE = 'cps-rs.admin-category';

    v_row.ID               := p_id;
    v_row.MENU_CODE        := p_code;
    v_row.MENU_NAME        := p_name;
    v_row.MENU_URL         := p_url;
    v_row.TREE_SORT        := p_sort;
    v_row.TREE_SORTS       := c_sorts || LPAD(TO_CHAR(p_sort), 6, '0');
    v_row.TREE_PATH        := c_path || p_id;
    v_row.TREE_LEVEL       := 4;
    v_row.TREE_LEAF        := 'Y';
    v_row.IS_HIDDEN        := '0';
    v_row.VERSION          := 1;
    v_row.CREATION_DATE    := SYSDATE;
    v_row.LAST_UPDATE_DATE := SYSDATE;
    v_row.CREATED_BY       := 'RS_PATCH';
    v_row.LAST_UPDATED_BY  := 'RS_PATCH';

    INSERT INTO APP_MENU VALUES v_row;
    DBMS_OUTPUT.PUT_LINE('已插入: ' || p_code || '  ' || p_name || '  sort=' || p_sort);
  END;
BEGIN
  -- 驾驶舱排在最前（管理端默认落地页）
  add_leaf('rsL00000000000000000000000000010', 'cps-rs.admin-cockpit', '驾驶舱',   '/rsadmincockpit', 5);
  -- 操作日志排在最后
  add_leaf('rsL00000000000000000000000000011', 'cps-rs.admin-log',     '操作日志', '/rsadminlog',    50);
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：管理端菜单项（期望 6 行，驾驶舱在最前、操作日志在最后）
PROMPT ============================================================
COL MENU_CODE FOR A26
COL MENU_NAME FOR A16
COL MENU_URL  FOR A20
SELECT TREE_SORT, MENU_CODE, MENU_NAME, MENU_URL, IS_HIDDEN
  FROM APP_MENU
 WHERE PARENT_ID = 'rsG00000000000000000000000000020'
 ORDER BY TREE_SORT;

EXIT
