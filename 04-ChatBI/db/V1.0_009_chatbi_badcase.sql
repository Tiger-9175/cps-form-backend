-- ============================================================
-- ChatBI Bad Case：处理状态、转金句回归集、门户菜单
-- ============================================================
SET DEFINE OFF;

-- 1) 反馈处理状态
BEGIN
    EXECUTE IMMEDIATE 'ALTER TABLE LCQD.CHATBI_FEEDBACK ADD (STATUS VARCHAR2(20) DEFAULT ''OPEN'', HANDLED_BY VARCHAR2(64), HANDLED_TIME DATE)';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -01430 THEN RAISE; END IF;
END;
/

UPDATE LCQD.CHATBI_FEEDBACK SET STATUS = 'OPEN' WHERE STATUS IS NULL;

BEGIN
    EXECUTE IMMEDIATE 'ALTER TABLE LCQD.CHATBI_FEEDBACK MODIFY (STATUS NOT NULL)';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE NOT IN (-01442, -02296) THEN RAISE; END IF;
END;
/

-- 2) 金句回归集（Bad Case 转入的草稿用例）
BEGIN
    EXECUTE IMMEDIATE q'[
        CREATE TABLE LCQD.CHATBI_GOLDEN_CASE (
            ID NUMBER PRIMARY KEY,
            FEEDBACK_ID NUMBER NOT NULL,
            QUESTION VARCHAR2(2000),
            EXPECTED_NOTE VARCHAR2(2000),
            STATUS VARCHAR2(20) DEFAULT 'DRAFT' NOT NULL,
            CREATED_BY VARCHAR2(64),
            CREATE_TIME DATE,
            CONSTRAINT UK_CHATBI_GOLDEN_FEEDBACK UNIQUE (FEEDBACK_ID)
        )
    ]';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -00955 THEN RAISE; END IF;
END;
/

BEGIN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE LCQD.SEQ_CHATBI_GOLDEN_CASE START WITH 1 INCREMENT BY 1';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -02289 THEN RAISE; END IF;
END;
/

COMMENT ON TABLE LCQD.CHATBI_GOLDEN_CASE IS 'ChatBI 金句回归集（Bad Case 转入的 DRAFT 用例）';
COMMENT ON COLUMN LCQD.CHATBI_FEEDBACK.STATUS IS 'OPEN/RESOLVED';

-- 3) 门户菜单：运营管理 → Bad Case
DECLARE
    v_row CPS5ALL.APP_MENU%ROWTYPE;
    v_parent CPS5ALL.APP_MENU%ROWTYPE;
    v_exists NUMBER;
BEGIN
    SELECT COUNT(1) INTO v_exists
      FROM CPS5ALL.APP_MENU
     WHERE MENU_CODE = 'cps-cb.badcases';
    IF v_exists = 0 THEN
        SELECT * INTO v_row FROM CPS5ALL.APP_MENU WHERE MENU_CODE = 'cps-cb.setting';
        SELECT * INTO v_parent FROM CPS5ALL.APP_MENU WHERE MENU_CODE = 'cps-cb.admin';

        v_row.ID := 'cbL' || LPAD(55, 29, '0');
        v_row.MENU_CODE := 'cps-cb.badcases';
        v_row.PARENT_ID := v_parent.ID;
        v_row.MENU_URL := '/cbbadcases';
        v_row.MENU_NAME := 'Bad Case';
        v_row.MENU_ICON := 'warning';
        v_row.TREE_SORT := 45;
        v_row.TREE_PATH := v_parent.TREE_PATH || '/' || v_row.ID;
        v_row.TREE_SORTS := v_parent.TREE_SORTS || '/000045';
        v_row.TREE_LEAF := 'Y';
        v_row.TREE_LEVEL := 4;
        v_row.CREATION_DATE := SYSDATE;
        v_row.LAST_UPDATE_DATE := SYSDATE;
        INSERT INTO CPS5ALL.APP_MENU VALUES v_row;
    END IF;
END;
/

COMMIT;
