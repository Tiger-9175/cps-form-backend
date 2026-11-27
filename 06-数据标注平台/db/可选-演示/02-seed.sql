-- ============================================================================
--  数据标注协作分发平台 · 02 演示种子数据
--  目标：schema LCQD（PDB XEPDB1）
--  幂等：先按固定 ID 段（900xxx）与业务编码清理，再重插；不影响自增序列产生的数据
--
--  演示内容：
--    · 4 个模板（图像框选 / 文本情感分类 / 文本实体标注 / 音频转写）
--    · 2 个数据集（6 张演示图 + 5 条评论）
--    · 3 个任务：城市道路框选（待领取）、评论情感分类（含待质检）、历史任务（已完成，用于看板）
--    · 2 名标注员 + 积分账户 + 积分流水 + 质检记录 + 结果版本
--
--  演示图片位于前端 public/demo/scene-0x.svg，FILE_URL 直接写 /demo/xxx，
--  生产环境由上传接口写入 /an-files/yyyyMM/uuid.ext。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 200
SET LINESIZE 300

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  PROCEDURE wipe(p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
  EXCEPTION WHEN OTHERS THEN NULL;
  END;
BEGIN
  -- 清理（先子后父；只清演示数据）
  wipe('DELETE FROM AN_SETTLEMENT_ITEM WHERE TASK_ID BETWEEN 900401 AND 900499');
  wipe('DELETE FROM AN_SETTLEMENT WHERE ID BETWEEN 900701 AND 900799');
  -- 清理演示过程中生成的空结算单（保留有明细的真实结算单）
  wipe('DELETE FROM AN_SETTLEMENT s WHERE NOT EXISTS
          (SELECT 1 FROM AN_SETTLEMENT_ITEM i WHERE i.SETTLEMENT_ID = s.ID)');
  wipe('DELETE FROM AN_ANNOTATION WHERE TASK_ITEM_ID BETWEEN 900501 AND 900599');
  wipe('DELETE FROM AN_QC_RECORD WHERE TASK_ITEM_ID BETWEEN 900501 AND 900599');
  -- 演示用户重新开始：流水/账户/档案按用户清理（含联调期间产生的记录）
  wipe(q'[DELETE FROM AN_POINT_LOG WHERE USER_ID IN ('u_li','u_zhang')]');
  wipe(q'[DELETE FROM AN_POINT_ACCOUNT WHERE USER_ID IN ('u_li','u_zhang')]');
  wipe(q'[DELETE FROM AN_MEMBER WHERE USER_ID IN ('u_li','u_zhang')]');
  wipe('DELETE FROM AN_POINT_LOG WHERE ID BETWEEN 900801 AND 900899');
  wipe('DELETE FROM AN_POINT_ACCOUNT WHERE ID BETWEEN 900701 AND 900799');
  wipe('DELETE FROM AN_MEMBER WHERE ID BETWEEN 900601 AND 900699');
  wipe('DELETE FROM AN_TASK_ITEM WHERE TASK_ID BETWEEN 900401 AND 900499');
  wipe('DELETE FROM AN_TASK WHERE ID BETWEEN 900401 AND 900499');
  wipe('DELETE FROM AN_DATASET_ITEM WHERE DATASET_ID BETWEEN 900201 AND 900299');
  wipe('DELETE FROM AN_DATASET_ITEM WHERE ID BETWEEN 900301 AND 900399');
  wipe('DELETE FROM AN_DATASET WHERE ID BETWEEN 900201 AND 900299');
  wipe('DELETE FROM AN_TEMPLATE WHERE ID BETWEEN 900101 AND 900199');
  COMMIT;

  --------------------------------------------------------------------------
  -- 1) 模板
  --------------------------------------------------------------------------
  INSERT INTO AN_TEMPLATE (ID, TEMPLATE_CODE, TEMPLATE_NAME, DATA_TYPE, TASK_TYPE, DESCRIPTION, SCHEMA_JSON, LABEL_COUNT, VERSION, STATUS, USE_COUNT, CREATE_BY, CREATE_TIME)
  VALUES (900101, 'TPL-IMG-BBOX', '通用目标框选', 'IMAGE', 'BBOX',
          '在图片上框选目标并选择类别，坐标为归一化值（0~1），便于任意分辨率复用。',
          q'[{"labels":[{"key":"person","name":"行人","color":"#ef4444"},{"key":"car","name":"机动车","color":"#3b82f6"},{"key":"bike","name":"非机动车","color":"#f59e0b"},{"key":"sign","name":"交通标志","color":"#10b981"},{"key":"other","name":"其他","color":"#8b5cf6"}],"fields":[{"key":"quality","name":"图像质量","type":"radio","options":["清晰","一般","模糊"],"default":"清晰"}],"rules":{"minBoxes":1,"allowEmpty":false,"note":"每个目标一个框，禁止框住整张图"}}]',
          5, 'v1.0', 'PUBLISHED', 2, 'admin', SYSDATE - 30);

  INSERT INTO AN_TEMPLATE (ID, TEMPLATE_CODE, TEMPLATE_NAME, DATA_TYPE, TASK_TYPE, DESCRIPTION, SCHEMA_JSON, LABEL_COUNT, VERSION, STATUS, USE_COUNT, CREATE_BY, CREATE_TIME)
  VALUES (900102, 'TPL-TEXT-CLS', '文本情感分类', 'TEXT', 'CLS',
          '对用户评论做单标签情感判断，可选填理由。',
          q'[{"labels":[{"key":"positive","name":"正面","color":"#10b981"},{"key":"neutral","name":"中性","color":"#64748b"},{"key":"negative","name":"负面","color":"#ef4444"}],"fields":[{"key":"reason","name":"判断理由","type":"textarea","maxLength":200}],"rules":{"multi":false,"minLabels":1}}]',
          3, 'v1.0', 'PUBLISHED', 1, 'admin', SYSDATE - 26);

  INSERT INTO AN_TEMPLATE (ID, TEMPLATE_CODE, TEMPLATE_NAME, DATA_TYPE, TASK_TYPE, DESCRIPTION, SCHEMA_JSON, LABEL_COUNT, VERSION, STATUS, USE_COUNT, CREATE_BY, CREATE_TIME)
  VALUES (900103, 'TPL-TEXT-NER', '文本实体标注', 'TEXT', 'NER',
          '选中文本片段并标注实体类型，支持同一片段多类型（以最后一次为准）。',
          q'[{"labels":[{"key":"person","name":"人名","color":"#3b82f6"},{"key":"org","name":"机构","color":"#8b5cf6"},{"key":"loc","name":"地点","color":"#10b981"},{"key":"time","name":"时间","color":"#f59e0b"},{"key":"product","name":"产品","color":"#ef4444"}],"fields":[],"rules":{"minEntities":1}}]',
          5, 'v1.0', 'DRAFT', 0, 'admin', SYSDATE - 20);

  INSERT INTO AN_TEMPLATE (ID, TEMPLATE_CODE, TEMPLATE_NAME, DATA_TYPE, TASK_TYPE, DESCRIPTION, SCHEMA_JSON, LABEL_COUNT, VERSION, STATUS, USE_COUNT, CREATE_BY, CREATE_TIME)
  VALUES (900104, 'TPL-AUDIO-ASR', '客服语音转写', 'AUDIO', 'TRANSCRIPT',
          '听音频转写文本，并按说话人切分区间。',
          q'[{"labels":[{"key":"agent","name":"客服","color":"#3b82f6"},{"key":"customer","name":"客户","color":"#10b981"}],"fields":[{"key":"transcript","name":"转写文本","type":"textarea","maxLength":2000}],"rules":{"minSegments":1}}]',
          2, 'v1.0', 'PUBLISHED', 0, 'admin', SYSDATE - 18);

  --------------------------------------------------------------------------
  -- 2) 数据集与样本
  --------------------------------------------------------------------------
  INSERT INTO AN_DATASET (ID, DATASET_CODE, DATASET_NAME, DATA_TYPE, DESCRIPTION, ITEM_TOTAL, STORAGE_TYPE, STATUS, OWNER_ID, OWNER_NAME, CREATE_BY, CREATE_TIME)
  VALUES (900201, 'DS-URBAN-6', '城市道路场景集', 'IMAGE', '6 张示意图片，覆盖行人/车辆/标志等目标，用于框选演示。', 6, 'FILE', 'ENABLED', 'admin', '平台管理员', 'admin', SYSDATE - 28);

  INSERT INTO AN_DATASET (ID, DATASET_CODE, DATASET_NAME, DATA_TYPE, DESCRIPTION, ITEM_TOTAL, STORAGE_TYPE, STATUS, OWNER_ID, OWNER_NAME, CREATE_BY, CREATE_TIME)
  VALUES (900202, 'DS-COMMENT-5', '电商评论样本集', 'TEXT', '5 条中文用户评论，用于情感分类演示。', 5, 'TEXT', 'ENABLED', 'admin', '平台管理员', 'admin', SYSDATE - 24);

  INSERT INTO AN_DATASET (ID, DATASET_CODE, DATASET_NAME, DATA_TYPE, DESCRIPTION, ITEM_TOTAL, STORAGE_TYPE, STATUS, OWNER_ID, OWNER_NAME, CREATE_BY, CREATE_TIME)
  VALUES (900203, 'DS-CALL-0', '客服通话待接入', 'AUDIO', '空数据集：演示音频上传后自动编目。', 0, 'FILE', 'ENABLED', 'admin', '平台管理员', 'admin', SYSDATE - 12);

  -- 图像样本（6）
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, FILE_NAME, FILE_PATH, FILE_URL, MIME_TYPE, FILE_SIZE, WIDTH, HEIGHT, META_JSON, STATUS, CREATE_TIME)
  VALUES (900301, 900201, 1, 'urban-01', 'scene-01.svg', '/demo/scene-01.svg', '/demo/scene-01.svg', 'image/svg+xml', 4200, 1200, 800, '{"scene":"十字路口"}', 'READY', SYSDATE - 28);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, FILE_NAME, FILE_PATH, FILE_URL, MIME_TYPE, FILE_SIZE, WIDTH, HEIGHT, META_JSON, STATUS, CREATE_TIME)
  VALUES (900302, 900201, 2, 'urban-02', 'scene-02.svg', '/demo/scene-02.svg', '/demo/scene-02.svg', 'image/svg+xml', 4200, 1200, 800, '{"scene":"公交站台"}', 'READY', SYSDATE - 28);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, FILE_NAME, FILE_PATH, FILE_URL, MIME_TYPE, FILE_SIZE, WIDTH, HEIGHT, META_JSON, STATUS, CREATE_TIME)
  VALUES (900303, 900201, 3, 'urban-03', 'scene-03.svg', '/demo/scene-03.svg', '/demo/scene-03.svg', 'image/svg+xml', 4200, 1200, 800, '{"scene":"停车场"}', 'READY', SYSDATE - 28);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, FILE_NAME, FILE_PATH, FILE_URL, MIME_TYPE, FILE_SIZE, WIDTH, HEIGHT, META_JSON, STATUS, CREATE_TIME)
  VALUES (900304, 900201, 4, 'urban-04', 'scene-04.svg', '/demo/scene-04.svg', '/demo/scene-04.svg', 'image/svg+xml', 4200, 1200, 800, '{"scene":"学校门口"}', 'READY', SYSDATE - 28);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, FILE_NAME, FILE_PATH, FILE_URL, MIME_TYPE, FILE_SIZE, WIDTH, HEIGHT, META_JSON, STATUS, CREATE_TIME)
  VALUES (900305, 900201, 5, 'urban-05', 'scene-05.svg', '/demo/scene-05.svg', '/demo/scene-05.svg', 'image/svg+xml', 4200, 1200, 800, '{"scene":"高架桥下"}', 'READY', SYSDATE - 28);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, FILE_NAME, FILE_PATH, FILE_URL, MIME_TYPE, FILE_SIZE, WIDTH, HEIGHT, META_JSON, STATUS, CREATE_TIME)
  VALUES (900306, 900201, 6, 'urban-06', 'scene-06.svg', '/demo/scene-06.svg', '/demo/scene-06.svg', 'image/svg+xml', 4200, 1200, 800, '{"scene":"夜间街道"}', 'READY', SYSDATE - 28);

  -- 文本样本（5）
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, CONTENT, STATUS, CREATE_TIME)
  VALUES (900307, 900202, 1, 'cm-01', '包装很用心，物流也快，第二天就到了，颜色和图片一致，非常满意！', 'READY', SYSDATE - 24);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, CONTENT, STATUS, CREATE_TIME)
  VALUES (900308, 900202, 2, 'cm-02', '东西还行，就是发货有点慢，等了五天才收到，客服回复也比较敷衍。', 'READY', SYSDATE - 24);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, CONTENT, STATUS, CREATE_TIME)
  VALUES (900309, 900202, 3, 'cm-03', '用了一周，屏幕偶发闪烁，联系售后已换新，整体服务态度不错。', 'READY', SYSDATE - 24);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, CONTENT, STATUS, CREATE_TIME)
  VALUES (900310, 900202, 4, 'cm-04', '一般般吧，能用，没有宣传的那么神奇，价格偏高。', 'READY', SYSDATE - 24);
  INSERT INTO AN_DATASET_ITEM (ID, DATASET_ID, ITEM_NO, ITEM_KEY, CONTENT, STATUS, CREATE_TIME)
  VALUES (900311, 900202, 5, 'cm-05', '第二次回购了，家里人都说好用，推荐给同事了。', 'READY', SYSDATE - 24);

  --------------------------------------------------------------------------
  -- 3) 任务
  --------------------------------------------------------------------------
  INSERT INTO AN_TASK (ID, TASK_CODE, TASK_NAME, TEMPLATE_ID, DATASET_ID, PUBLISHER_ID, PUBLISHER_NAME, DATA_TYPE, TASK_TYPE,
                       DIFFICULTY, DESCRIPTION, REQUIREMENT, TOTAL_ITEMS, CLAIMED_ITEMS, DONE_ITEMS, PASSED_ITEMS,
                       PRICE_PER_ITEM, POINT_PER_ITEM, TOTAL_BUDGET, QUOTA_PER_USER, CLAIM_MODE, START_TIME, DEADLINE,
                       STATUS, PUBLISH_TIME, CREATE_BY, CREATE_TIME)
  VALUES (900401, 'TASK-AN-0001', '城市道路目标框选（一期）', 900101, 900201, 'admin', '平台管理员', 'IMAGE', 'BBOX',
          'NORMAL', '为自动驾驶感知模型准备道路场景目标框，标注行人、机动车、非机动车与交通标志。',
          '1. 只框完整目标；2. 遮挡面积超过 70% 不框；3. 夜间图片注意反光区域。',
          6, 0, 0, 0, 0.80, 8, 4.80, 3, 'CLAIM', SYSDATE - 6, SYSDATE + 14,
          'PUBLISHED', SYSDATE - 6, 'admin', SYSDATE - 6);

  INSERT INTO AN_TASK (ID, TASK_CODE, TASK_NAME, TEMPLATE_ID, DATASET_ID, PUBLISHER_ID, PUBLISHER_NAME, DATA_TYPE, TASK_TYPE,
                       DIFFICULTY, DESCRIPTION, REQUIREMENT, TOTAL_ITEMS, CLAIMED_ITEMS, DONE_ITEMS, PASSED_ITEMS,
                       PRICE_PER_ITEM, POINT_PER_ITEM, TOTAL_BUDGET, QUOTA_PER_USER, CLAIM_MODE, START_TIME, DEADLINE,
                       STATUS, PUBLISH_TIME, CREATE_BY, CREATE_TIME)
  VALUES (900402, 'TASK-AN-0002', '电商评论情感分类', 900102, 900202, 'admin', '平台管理员', 'TEXT', 'CLS',
          'EASY', '对 5 条电商评论打情感标签，用于客服质检模型的训练集。',
          '1. 只选一个标签；2. 含明显抱怨即判负面；3. 理由不超过 50 字。',
          5, 3, 3, 2, 0.30, 3, 1.50, 0, 'CLAIM', SYSDATE - 4, SYSDATE + 10,
          'IN_PROGRESS', SYSDATE - 4, 'admin', SYSDATE - 4);

  INSERT INTO AN_TASK (ID, TASK_CODE, TASK_NAME, TEMPLATE_ID, DATASET_ID, PUBLISHER_ID, PUBLISHER_NAME, DATA_TYPE, TASK_TYPE,
                       DIFFICULTY, DESCRIPTION, REQUIREMENT, TOTAL_ITEMS, CLAIMED_ITEMS, DONE_ITEMS, PASSED_ITEMS,
                       PRICE_PER_ITEM, POINT_PER_ITEM, TOTAL_BUDGET, QUOTA_PER_USER, CLAIM_MODE, START_TIME, DEADLINE,
                       STATUS, PUBLISH_TIME, CREATE_BY, CREATE_TIME)
  VALUES (900403, 'TASK-AN-0003', '历史任务·交通标志框选', 900101, 900201, 'admin', '平台管理员', 'IMAGE', 'BBOX',
          'NORMAL', '已完成任务，用于看板与结算演示。',
          '同上。', 4, 4, 4, 4, 0.80, 8, 3.20, 0, 'CLAIM', SYSDATE - 16, SYSDATE - 3,
          'COMPLETED', SYSDATE - 16, 'admin', SYSDATE - 16);

  --------------------------------------------------------------------------
  -- 4) 任务包（任务 1：6 包待领取）
  --------------------------------------------------------------------------
  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, STATUS, PRICE_AMOUNT, POINT_AMOUNT, CREATE_TIME)
  SELECT 900500 + ROWNUM, 900401, 900300 + ROWNUM, ROWNUM, 'PENDING', 0.80, 8, SYSDATE - 6
    FROM DUAL CONNECT BY ROWNUM <= 6;

  -- 任务 2：2 通过 / 1 待质检 / 2 待领取
  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, ASSIGNEE_ID, ASSIGNEE_NAME, STATUS, RESULT_JSON, SUBMIT_COUNT,
                            CLAIM_TIME, SUBMIT_TIME, QC_USER_ID, QC_USER_NAME, QC_TIME, QC_REMARK, QC_SCORE,
                            PRICE_AMOUNT, POINT_AMOUNT, VERSION_NO, CREATE_TIME, UPDATE_TIME)
  VALUES (900511, 900402, 900307, 1, 'u_li', '李工', 'QC_PASSED',
          '{"labels":["positive"],"reason":"物流快、与描述一致，整体满意"}',
          1, SYSDATE - 3, SYSDATE - 2, 'admin', '平台管理员', SYSDATE - 1, '标注准确', 95,
          0.30, 3, 1, SYSDATE - 4, SYSDATE - 1);

  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, ASSIGNEE_ID, ASSIGNEE_NAME, STATUS, RESULT_JSON, SUBMIT_COUNT,
                            CLAIM_TIME, SUBMIT_TIME, QC_USER_ID, QC_USER_NAME, QC_TIME, QC_REMARK, QC_SCORE,
                            PRICE_AMOUNT, POINT_AMOUNT, VERSION_NO, CREATE_TIME, UPDATE_TIME)
  VALUES (900512, 900402, 900308, 2, 'u_li', '李工', 'QC_PASSED',
          '{"labels":["negative"],"reason":"发货慢且客服敷衍，负面"}',
          1, SYSDATE - 3, SYSDATE - 2, 'admin', '平台管理员', SYSDATE - 1, '准确', 90,
          0.30, 3, 1, SYSDATE - 4, SYSDATE - 1);

  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, ASSIGNEE_ID, ASSIGNEE_NAME, STATUS, RESULT_JSON, SUBMIT_COUNT,
                            CLAIM_TIME, SUBMIT_TIME, PRICE_AMOUNT, POINT_AMOUNT, VERSION_NO, CREATE_TIME, UPDATE_TIME)
  VALUES (900513, 900402, 900309, 3, 'u_li', '李工', 'SUBMITTED',
          '{"labels":["neutral"],"reason":"问题已解决但体验有波动"}',
          1, SYSDATE - 1, SYSDATE - 1, 0.30, 3, 1, SYSDATE - 4, SYSDATE - 1);

  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, STATUS, PRICE_AMOUNT, POINT_AMOUNT, CREATE_TIME)
  VALUES (900514, 900402, 900310, 4, 'PENDING', 0.30, 3, SYSDATE - 4);
  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, STATUS, PRICE_AMOUNT, POINT_AMOUNT, CREATE_TIME)
  VALUES (900515, 900402, 900311, 5, 'PENDING', 0.30, 3, SYSDATE - 4);

  -- 任务 3：4 包已验收（历史数据）
  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, ASSIGNEE_ID, ASSIGNEE_NAME, STATUS, RESULT_JSON, SUBMIT_COUNT,
                            CLAIM_TIME, SUBMIT_TIME, ACCEPT_TIME, QC_USER_ID, QC_USER_NAME, QC_TIME, QC_REMARK, QC_SCORE,
                            PRICE_AMOUNT, POINT_AMOUNT, VERSION_NO, CREATE_TIME, UPDATE_TIME)
  VALUES (900521, 900403, 900301, 1, 'u_li', '李工', 'ACCEPTED',
          '{"boxes":[{"label":"person","x":0.12,"y":0.42,"w":0.10,"h":0.30},{"label":"car","x":0.46,"y":0.55,"w":0.22,"h":0.16}],"quality":"清晰"}',
          1, SYSDATE - 12, SYSDATE - 11, SYSDATE - 8, 'admin', '平台管理员', SYSDATE - 10, '框选完整', 96,
          0.80, 8, 1, SYSDATE - 16, SYSDATE - 8);
  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, ASSIGNEE_ID, ASSIGNEE_NAME, STATUS, RESULT_JSON, SUBMIT_COUNT,
                            CLAIM_TIME, SUBMIT_TIME, ACCEPT_TIME, QC_USER_ID, QC_USER_NAME, QC_TIME, QC_REMARK, QC_SCORE,
                            PRICE_AMOUNT, POINT_AMOUNT, VERSION_NO, CREATE_TIME, UPDATE_TIME)
  VALUES (900522, 900403, 900302, 2, 'u_li', '李工', 'ACCEPTED',
          '{"boxes":[{"label":"bike","x":0.30,"y":0.50,"w":0.08,"h":0.22}],"quality":"一般"}',
          1, SYSDATE - 12, SYSDATE - 10, SYSDATE - 8, 'admin', '平台管理员', SYSDATE - 9, '通过', 88,
          0.80, 8, 1, SYSDATE - 16, SYSDATE - 8);
  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, ASSIGNEE_ID, ASSIGNEE_NAME, STATUS, RESULT_JSON, SUBMIT_COUNT,
                            CLAIM_TIME, SUBMIT_TIME, ACCEPT_TIME, QC_USER_ID, QC_USER_NAME, QC_TIME, QC_REMARK, QC_SCORE,
                            PRICE_AMOUNT, POINT_AMOUNT, VERSION_NO, CREATE_TIME, UPDATE_TIME)
  VALUES (900523, 900403, 900303, 3, 'u_li', '李工', 'ACCEPTED',
          '{"boxes":[{"label":"sign","x":0.72,"y":0.18,"w":0.06,"h":0.10}],"quality":"清晰"}',
          1, SYSDATE - 12, SYSDATE - 9, SYSDATE - 8, 'admin', '平台管理员', SYSDATE - 9, '通过', 92,
          0.80, 8, 1, SYSDATE - 16, SYSDATE - 8);
  INSERT INTO AN_TASK_ITEM (ID, TASK_ID, DATASET_ITEM_ID, ITEM_NO, ASSIGNEE_ID, ASSIGNEE_NAME, STATUS, RESULT_JSON, SUBMIT_COUNT,
                            CLAIM_TIME, SUBMIT_TIME, ACCEPT_TIME, QC_USER_ID, QC_USER_NAME, QC_TIME, QC_REMARK, QC_SCORE,
                            PRICE_AMOUNT, POINT_AMOUNT, VERSION_NO, CREATE_TIME, UPDATE_TIME)
  VALUES (900524, 900403, 900304, 4, 'u_li', '李工', 'ACCEPTED',
          '{"boxes":[{"label":"person","x":0.20,"y":0.40,"w":0.12,"h":0.34}],"quality":"清晰"}',
          1, SYSDATE - 12, SYSDATE - 9, SYSDATE - 8, 'admin', '平台管理员', SYSDATE - 9, '通过', 90,
          0.80, 8, 1, SYSDATE - 16, SYSDATE - 8);

  --------------------------------------------------------------------------
  -- 5) 结果版本 + 质检记录
  --------------------------------------------------------------------------
  INSERT INTO AN_ANNOTATION (ID, TASK_ITEM_ID, VERSION_NO, RESULT_JSON, SUBMIT_BY, SUBMIT_TIME, STATUS, QC_REMARK, CREATE_TIME)
  VALUES (900951, 900511, 1, '{"labels":["positive"],"reason":"物流快、与描述一致，整体满意"}', 'u_li', SYSDATE - 2, 'APPROVED', '标注准确', SYSDATE - 2);
  INSERT INTO AN_ANNOTATION (ID, TASK_ITEM_ID, VERSION_NO, RESULT_JSON, SUBMIT_BY, SUBMIT_TIME, STATUS, QC_REMARK, CREATE_TIME)
  VALUES (900952, 900512, 1, '{"labels":["negative"],"reason":"发货慢且客服敷衍，负面"}', 'u_li', SYSDATE - 2, 'APPROVED', '准确', SYSDATE - 2);
  INSERT INTO AN_ANNOTATION (ID, TASK_ITEM_ID, VERSION_NO, RESULT_JSON, SUBMIT_BY, SUBMIT_TIME, STATUS, CREATE_TIME)
  VALUES (900953, 900513, 1, '{"labels":["neutral"],"reason":"问题已解决但体验有波动"}', 'u_li', SYSDATE - 1, 'SUBMITTED', SYSDATE - 1);
  INSERT INTO AN_ANNOTATION (ID, TASK_ITEM_ID, VERSION_NO, RESULT_JSON, SUBMIT_BY, SUBMIT_TIME, STATUS, QC_REMARK, CREATE_TIME)
  SELECT 900960 + ROWNUM, 900520 + ROWNUM, 1, RESULT_JSON, 'u_li', SUBMIT_TIME, 'APPROVED', QC_REMARK, SUBMIT_TIME
    FROM AN_TASK_ITEM WHERE ID BETWEEN 900521 AND 900524;

  INSERT INTO AN_QC_RECORD (ID, TASK_ID, TASK_ITEM_ID, QC_USER_ID, QC_USER_NAME, QC_RESULT, SCORE, ISSUE_TYPE, REMARK, TIME_COST_MS, CREATE_TIME)
  VALUES (900901, 900402, 900511, 'admin', '平台管理员', 'PASS', 95, 'NONE', '标注准确', 42000, SYSDATE - 1);
  INSERT INTO AN_QC_RECORD (ID, TASK_ID, TASK_ITEM_ID, QC_USER_ID, QC_USER_NAME, QC_RESULT, SCORE, ISSUE_TYPE, REMARK, TIME_COST_MS, CREATE_TIME)
  VALUES (900902, 900402, 900512, 'admin', '平台管理员', 'PASS', 90, 'NONE', '准确', 38000, SYSDATE - 1);
  INSERT INTO AN_QC_RECORD (ID, TASK_ID, TASK_ITEM_ID, QC_USER_ID, QC_USER_NAME, QC_RESULT, SCORE, ISSUE_TYPE, REMARK, TIME_COST_MS, CREATE_TIME)
  SELECT 900910 + ROWNUM, 900403, 900520 + ROWNUM, 'admin', '平台管理员', 'PASS', QC_SCORE, 'NONE', QC_REMARK, 40000, QC_TIME
    FROM AN_TASK_ITEM WHERE ID BETWEEN 900521 AND 900524;

  --------------------------------------------------------------------------
  -- 6) 标注员 + 积分
  --------------------------------------------------------------------------
  INSERT INTO AN_MEMBER (ID, USER_ID, USER_NAME, LEVEL_NO, SKILLS, STATUS, TOTAL_CLAIMED, TOTAL_DONE, TOTAL_PASSED, PASS_RATE, TOTAL_POINTS, JOIN_TIME, LAST_ACTIVE_TIME)
  VALUES (900601, 'u_li', '李工', 'SILVER', '图像框选,文本分类', 'ACTIVE', 7, 7, 6, 85.71, 32, SYSDATE - 40, SYSDATE - 1);
  INSERT INTO AN_MEMBER (ID, USER_ID, USER_NAME, LEVEL_NO, SKILLS, STATUS, TOTAL_CLAIMED, TOTAL_DONE, TOTAL_PASSED, PASS_RATE, TOTAL_POINTS, JOIN_TIME, LAST_ACTIVE_TIME)
  VALUES (900602, 'u_zhang', '张工', 'BRONZE', '文本分类,实体标注', 'ACTIVE', 0, 0, 0, 0, 0, SYSDATE - 20, SYSDATE - 2);

  INSERT INTO AN_POINT_ACCOUNT (ID, USER_ID, USER_NAME, BALANCE, TOTAL_EARNED, TOTAL_PAID, FROZEN, CREATE_TIME, UPDATE_TIME)
  VALUES (900701, 'u_li', '李工', 32, 32, 0, 0, SYSDATE - 40, SYSDATE - 8);
  INSERT INTO AN_POINT_ACCOUNT (ID, USER_ID, USER_NAME, BALANCE, TOTAL_EARNED, TOTAL_PAID, FROZEN, CREATE_TIME, UPDATE_TIME)
  VALUES (900702, 'u_zhang', '张工', 0, 0, 0, 0, SYSDATE - 20, SYSDATE - 2);

  INSERT INTO AN_POINT_LOG (ID, USER_ID, USER_NAME, CHANGE_TYPE, AMOUNT, BALANCE_AFTER, BIZ_TYPE, BIZ_ID, REMARK, CREATE_TIME)
  VALUES (900801, 'u_li', '李工', 'EARN', 8, 8,  'TASK', 900521, '任务验收：历史任务·交通标志框选 #1', SYSDATE - 8);
  INSERT INTO AN_POINT_LOG (ID, USER_ID, USER_NAME, CHANGE_TYPE, AMOUNT, BALANCE_AFTER, BIZ_TYPE, BIZ_ID, REMARK, CREATE_TIME)
  VALUES (900802, 'u_li', '李工', 'EARN', 8, 16, 'TASK', 900522, '任务验收：历史任务·交通标志框选 #2', SYSDATE - 8);
  INSERT INTO AN_POINT_LOG (ID, USER_ID, USER_NAME, CHANGE_TYPE, AMOUNT, BALANCE_AFTER, BIZ_TYPE, BIZ_ID, REMARK, CREATE_TIME)
  VALUES (900803, 'u_li', '李工', 'EARN', 8, 24, 'TASK', 900523, '任务验收：历史任务·交通标志框选 #3', SYSDATE - 8);
  INSERT INTO AN_POINT_LOG (ID, USER_ID, USER_NAME, CHANGE_TYPE, AMOUNT, BALANCE_AFTER, BIZ_TYPE, BIZ_ID, REMARK, CREATE_TIME)
  VALUES (900804, 'u_li', '李工', 'EARN', 8, 32, 'TASK', 900524, '任务验收：历史任务·交通标志框选 #4', SYSDATE - 8);

  --------------------------------------------------------------------------
  -- 7) 演示结算单（李工 · 历史任务 4 包 · 待发放）
  --------------------------------------------------------------------------
  INSERT INTO AN_SETTLEMENT (ID, SETTLE_CODE, USER_ID, USER_NAME, PERIOD_START, PERIOD_END,
                             ITEM_COUNT, AMOUNT, POINT_AMOUNT, STATUS, CREATE_BY, CREATE_TIME)
  VALUES (900701, 'ST-DEMO-0001', 'u_li', '李工', TRUNC(SYSDATE) - 30, TRUNC(SYSDATE),
          4, 3.20, 32, 'PENDING', 'admin', SYSDATE - 7);

  INSERT INTO AN_SETTLEMENT_ITEM (ID, SETTLEMENT_ID, TASK_ID, TASK_ITEM_ID, TASK_NAME, AMOUNT, POINT_AMOUNT, CREATE_TIME)
  SELECT 900750 + ROWNUM, 900701, ti.TASK_ID, ti.ID, t.TASK_NAME, ti.PRICE_AMOUNT, ti.POINT_AMOUNT, SYSDATE - 7
    FROM AN_TASK_ITEM ti
    JOIN AN_TASK t ON t.ID = ti.TASK_ID
   WHERE ti.ID BETWEEN 900521 AND 900524;

  UPDATE AN_TASK_ITEM SET SETTLEMENT_ID = 900701 WHERE ID BETWEEN 900521 AND 900524;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-seed]: 演示数据写入完成');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-seed]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  自检：模板/数据集/样本/任务/任务包/积分
PROMPT ============================================================
SELECT 'TEMPLATE' AS OBJ, COUNT(*) CNT FROM AN_TEMPLATE
UNION ALL SELECT 'DATASET', COUNT(*) FROM AN_DATASET
UNION ALL SELECT 'DATASET_ITEM', COUNT(*) FROM AN_DATASET_ITEM
UNION ALL SELECT 'TASK', COUNT(*) FROM AN_TASK
UNION ALL SELECT 'TASK_ITEM', COUNT(*) FROM AN_TASK_ITEM
UNION ALL SELECT 'QC_RECORD', COUNT(*) FROM AN_QC_RECORD
UNION ALL SELECT 'POINT_LOG', COUNT(*) FROM AN_POINT_LOG;
