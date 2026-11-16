-- ============================================================
-- ChatBI Bad Case 2.0：归因/分派/SLA + 金句管理独立模块
-- ============================================================
SET DEFINE OFF;

-- 1) Bad Case 归因、分派、SLA
BEGIN
    EXECUTE IMMEDIATE 'ALTER TABLE LCQD.CHATBI_FEEDBACK ADD (ROOT_CAUSE VARCHAR2(64), ASSIGNEE VARCHAR2(64), DUE_TIME DATE, RESOLVED_TIME DATE)';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -01430 THEN RAISE; END IF;
END;
/

-- 2) 金句期望与启用状态
BEGIN
    EXECUTE IMMEDIATE 'ALTER TABLE LCQD.CHATBI_GOLDEN_CASE ADD (EXPECTED_OPERATOR VARCHAR2(64), EXPECTED_ROWS VARCHAR2(64), EXPECTED_COLUMNS VARCHAR2(500), ACTIVE VARCHAR2(1) DEFAULT ''N'', UPDATED_BY VARCHAR2(64), UPDATE_TIME DATE)';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -01430 THEN RAISE; END IF;
END;
/

COMMENT ON COLUMN LCQD.CHATBI_FEEDBACK.ROOT_CAUSE IS 'METRIC_MISSING/METRIC_MATCH/OPERATOR/DATA/DISPLAY/OTHER';
COMMENT ON COLUMN LCQD.CHATBI_FEEDBACK.ASSIGNEE IS '处理人';
COMMENT ON COLUMN LCQD.CHATBI_GOLDEN_CASE.EXPECTED_OPERATOR IS '期望算子/口径';
COMMENT ON COLUMN LCQD.CHATBI_GOLDEN_CASE.ACTIVE IS 'Y/N';

-- 3) 门户菜单：运营管理 → 金句管理
DECLARE
    v_row CPS5ALL.APP_MENU%ROWTYPE;
    v_parent CPS5ALL.APP_MENU%ROWTYPE;
    v_exists NUMBER;
BEGIN
    SELECT COUNT(1) INTO v_exists
      FROM CPS5ALL.APP_MENU
     WHERE MENU_CODE = 'cps-cb.goldencases';
    IF v_exists = 0 THEN
        SELECT * INTO v_row FROM CPS5ALL.APP_MENU WHERE MENU_CODE = 'cps-cb.setting';
        SELECT * INTO v_parent FROM CPS5ALL.APP_MENU WHERE MENU_CODE = 'cps-cb.admin';

        v_row.ID := 'cbL' || LPAD(56, 29, '0');
        v_row.MENU_CODE := 'cps-cb.goldencases';
        v_row.PARENT_ID := v_parent.ID;
        v_row.MENU_URL := '/cbgoldencases';
        v_row.MENU_NAME := '金句管理';
        v_row.MENU_ICON := 'bulb';
        v_row.TREE_SORT := 46;
        v_row.TREE_PATH := v_parent.TREE_PATH || '/' || v_row.ID;
        v_row.TREE_SORTS := v_parent.TREE_SORTS || '/000046';
        v_row.TREE_LEAF := 'Y';
        v_row.TREE_LEVEL := 4;
        v_row.CREATION_DATE := SYSDATE;
        v_row.LAST_UPDATE_DATE := SYSDATE;
        INSERT INTO CPS5ALL.APP_MENU VALUES v_row;
    END IF;
END;
/

COMMIT;
