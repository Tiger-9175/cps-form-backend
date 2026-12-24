-- LCQD。先查同名编码。若同一编码出现多次或模式不是 MARKET_TOOL，先核对，暂停导入。
SELECT AGENT_CODE, AGENT_NAME, ACCESS_MODE, STATUS
FROM LCQD.DG_AGENT
WHERE AGENT_CODE IN ('presenton', 'comfyui', 'mineru', 'openwebui', 'doc-translator', 'file-audit', 'cf-tts', 'cf-image', 'weknora', 'koma')
ORDER BY AGENT_CODE;

-- 每个应用一条 INSERT，已存在的编码跳过，不覆盖现场数据。导入期间暂停目录编辑。

-- 1. PPT 制作
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'presenton', 'PPT 制作', '文档与演示', '输入主题直接生成可编辑 PPT，保留个人作品', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'http://168.168.9.3:15003/login', 'presenton-cps',
       '{"icon":"ppt","sortNo":10,"probeUrl":"http://168.168.9.3:15003/login","capacityModels":[],"capacitySlots":0}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'presenton');

-- 2. 图像生成
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'comfyui', '图像生成', '图像与视频', '文生图 / 图生图工作流（共享工具）', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'http://168.168.9.3:8188/', NULL,
       '{"icon":"image","sortNo":20,"probeUrl":"http://168.168.9.3:8188/","capacityModels":["Qwen-Image-2.1"],"capacitySlots":2}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'comfyui');

-- 3. 文档解析
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'mineru', '文档解析', '文档与演示', 'OCR 与版面解析（共享工具）', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'http://168.168.9.3:17860/', NULL,
       '{"icon":"ocr","sortNo":30,"probeUrl":"http://168.168.9.3:17860/","capacityModels":[],"capacitySlots":0}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'mineru');

-- 4. 智能对话
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'openwebui', '智能对话', '对话与写作', '内网大模型通用问答，保留个人对话历史', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'https://168.168.9.3:14303/auth', 'openwebui-cps',
       '{"icon":"chat","sortNo":40,"probeUrl":"https://168.168.9.3:14303/auth","capacityModels":[],"capacitySlots":0}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'openwebui');

-- 5. 文档翻译
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'doc-translator', '文档翻译', '文档与演示', '批量文档翻译工作台（共享，无个人隔离）', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'https://168.168.9.3:14306/#/workbench', NULL,
       '{"icon":"translate","sortNo":50,"probeUrl":"https://168.168.9.3:14306/#/workbench","capacityModels":[],"capacitySlots":0}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'doc-translator');

-- 6. 通用文件审核
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'file-audit', '通用文件审核', '文档与演示', '文件审核与标准比对（共享工具）', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'https://168.168.9.3:14314/', NULL,
       '{"icon":"audit","sortNo":60,"probeUrl":"https://168.168.9.3:14314/","capacityModels":[],"capacitySlots":0}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'file-audit');

-- 7. CF 调音台
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'cf-tts', 'CF 调音台', '音频', '文本转语音调音台（共享工具）', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'http://168.168.9.3:18801/', NULL,
       '{"icon":"audio","sortNo":70,"probeUrl":"http://168.168.9.3:18801/","capacityModels":["Qwen3-TTS-1.7B"],"capacitySlots":4}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'cf-tts');

-- 8. CF 生图工作台
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'cf-image', 'CF 生图工作台', '图像与视频', 'Qwen-Image 系列统一生图入口（共享工具）', 'PUBLISHED', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'http://168.168.9.3:18080/', NULL,
       '{"icon":"image","sortNo":80,"probeUrl":"http://168.168.9.3:18080/","capacityModels":["Qwen-Image-2.1"],"capacitySlots":2}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'cf-image');

-- 9. 知识库
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'weknora', '知识库', '知识库', '企业知识库与智能问答（OIDC 免密，首次登录自动建空间）', 'OFFLINE', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'http://168.168.9.3:18185/', 'weknora-cps',
       '{"icon":"knowledge","sortNo":90,"probeUrl":"http://168.168.9.3:18185/","capacityModels":["Qwen3-Embedding-8B","Qwen3-Reranker-8B"],"capacitySlots":0}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'weknora');

-- 10. 视频摘要
INSERT INTO LCQD.DG_AGENT
    (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
     PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
     MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
SELECT LCQD.SEQ_DG_AGENT.NEXTVAL, 'koma', '视频摘要', '视频与音频', '视频摘要、字幕与关键帧（首次使用需在 Gitea 确认一次授权）', 'OFFLINE', 'v1.0',
       '平台预置', 'CPS', 'MARKET_TOOL', 'https://168.168.9.3:14307/', 'gitea-cps',
       '{"icon":"video","sortNo":95,"probeUrl":"https://168.168.9.3:14307/","capacityModels":["Qwen3-ASR-1.7B"],"capacitySlots":0}', 0, 0, 0, 0, SYSDATE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM LCQD.DG_AGENT WHERE AGENT_CODE = 'koma');

-- 在同一窗口执行 03 核对后点提交。如有错误，点回滚。
