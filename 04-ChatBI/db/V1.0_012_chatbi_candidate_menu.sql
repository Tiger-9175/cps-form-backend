-- 门户菜单：运营管理 → 点赞候选
SET DEFINE OFF;

DECLARE
    v_row CPS5ALL.APP_MENU%ROWTYPE;
    v_parent CPS5ALL.APP_MENU%ROWTYPE;
    v_exists NUMBER;
BEGIN
    SELECT COUNT(1) INTO v_exists
      FROM CPS5ALL.APP_MENU
     WHERE MENU_CODE = 'cps-cb.candidates';
    IF v_exists = 0 THEN
        SELECT * INTO v_row FROM CPS5ALL.APP_MENU WHERE MENU_CODE = 'cps-cb.setting';
        SELECT * INTO v_parent FROM CPS5ALL.APP_MENU WHERE MENU_CODE = 'cps-cb.admin';

        v_row.ID := 'cbL' || LPAD(57, 29, '0');
        v_row.MENU_CODE := 'cps-cb.candidates';
        v_row.PARENT_ID := v_parent.ID;
        v_row.MENU_URL := '/cbcandidates';
        v_row.MENU_NAME := '点赞候选';
        v_row.MENU_ICON := 'like';
        v_row.TREE_SORT := 44;
        v_row.TREE_PATH := v_parent.TREE_PATH || '/' || v_row.ID;
        v_row.TREE_SORTS := v_parent.TREE_SORTS || '/000044';
        v_row.TREE_LEAF := 'Y';
        v_row.TREE_LEVEL := 4;
        v_row.CREATION_DATE := SYSDATE;
        v_row.LAST_UPDATE_DATE := SYSDATE;
        INSERT INTO CPS5ALL.APP_MENU VALUES v_row;
    END IF;
END;
/

COMMIT;
