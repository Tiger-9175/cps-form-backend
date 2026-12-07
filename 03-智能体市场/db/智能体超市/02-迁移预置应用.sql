-- 在 LCQD 执行。以本包 10 条预置配置为基线，有现场改动时先核对本脚本的值。
-- 已存在的同编码超市应用保留现值；其他类型或重复编码会拒绝整批迁移。
WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK
DECLARE
    v_count NUMBER;
    v_market_count NUMBER;
    PROCEDURE add_agent(p_code VARCHAR2, p_name VARCHAR2, p_category VARCHAR2,
                        p_description VARCHAR2, p_status VARCHAR2, p_url VARCHAR2,
                        p_client VARCHAR2, p_profile VARCHAR2) IS
    BEGIN
        SELECT COUNT(*), COUNT(CASE WHEN ACCESS_MODE = 'MARKET_TOOL' THEN 1 END)
          INTO v_count, v_market_count FROM DG_AGENT WHERE AGENT_CODE = p_code;
        IF v_count > 1 OR (v_count = 1 AND v_market_count <> 1) THEN
            RAISE_APPLICATION_ERROR(-20003, '应用编码冲突：' || p_code);
        END IF;
        IF v_count = 0 THEN
            INSERT INTO DG_AGENT (ID, AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, STATUS, VERSION,
                                  PUBLISHER_NAME, MODEL_PROVIDER, ACCESS_MODE, AGENT_URL, MARKET_CLIENT_ID,
                                  MARKET_PROFILE, RATING, RATING_COUNT, USE_COUNT, FAVORITE_COUNT, CREATE_TIME)
            VALUES (SEQ_DG_AGENT.NEXTVAL, p_code, p_name, p_category, p_description, p_status, 'v1.0',
                    '平台预置', 'CPS', 'MARKET_TOOL', p_url, p_client, p_profile, 0, 0, 0, 0, SYSDATE);
        END IF;
    END;
BEGIN
    IF USER <> 'LCQD' THEN
        RAISE_APPLICATION_ERROR(-20001, '请使用 LCQD 方案拥有者执行');
    END IF;
    LOCK TABLE DG_AGENT IN SHARE ROW EXCLUSIVE MODE;
    add_agent('presenton', 'PPT 制作', '文档与演示', '输入主题直接生成可编辑 PPT，保留个人作品', 'PUBLISHED', 'http://168.168.9.3:15003/login', 'presenton-cps', '{"icon":"ppt","sortNo":10,"probeUrl":"http://168.168.9.3:15003/login","capacityModels":["DeepSeekV41-Flash"],"capacitySlots":0}');
    add_agent('comfyui', '图像生成', '图像与视频', '文生图 / 图生图工作流（共享工具）', 'PUBLISHED', 'http://168.168.9.3:8188/', NULL, '{"icon":"image","sortNo":20,"probeUrl":"http://168.168.9.3:8188/","capacityModels":["Qwen-Image-2.1"],"capacitySlots":2}');
    add_agent('mineru', '文档解析', '文档与演示', 'OCR 与版面解析（共享工具）', 'PUBLISHED', 'http://168.168.9.3:17860/', NULL, '{"icon":"ocr","sortNo":30,"probeUrl":"http://168.168.9.3:17860/","capacityModels":[],"capacitySlots":0}');
    add_agent('openwebui', '智能对话', '对话与写作', '内网大模型通用问答，保留个人对话历史', 'PUBLISHED', 'https://168.168.9.3:14303/auth', 'openwebui-cps', '{"icon":"chat","sortNo":40,"probeUrl":"https://168.168.9.3:14303/auth","capacityModels":["DeepSeekV41-Flash"],"capacitySlots":0}');
    add_agent('doc-translator', '文档翻译', '文档与演示', '批量文档翻译工作台（共享，无个人隔离）', 'PUBLISHED', 'https://168.168.9.3:14306/#/workbench', NULL, '{"icon":"translate","sortNo":50,"probeUrl":"https://168.168.9.3:14306/#/workbench","capacityModels":["DeepSeekV41-Flash"],"capacitySlots":0}');
    add_agent('file-audit', '通用文件审核', '文档与演示', '文件审核与标准比对（共享工具）', 'PUBLISHED', 'https://168.168.9.3:14314/', NULL, '{"icon":"audit","sortNo":60,"probeUrl":"https://168.168.9.3:14314/","capacityModels":["DeepSeekV41-Flash"],"capacitySlots":0}');
    add_agent('cf-tts', 'CF 调音台', '音频', '文本转语音调音台（共享工具）', 'PUBLISHED', 'http://168.168.9.3:18801/', NULL, '{"icon":"audio","sortNo":70,"probeUrl":"http://168.168.9.3:18801/","capacityModels":["Qwen3-TTS-1.7B"],"capacitySlots":4}');
    add_agent('cf-image', 'CF 生图工作台', '图像与视频', 'Qwen-Image 系列统一生图入口（共享工具）', 'PUBLISHED', 'http://168.168.9.3:18080/', NULL, '{"icon":"image","sortNo":80,"probeUrl":"http://168.168.9.3:18080/","capacityModels":["Qwen-Image-2.1"],"capacitySlots":2}');
    add_agent('weknora', '知识库', '知识库', '企业知识库与智能问答（OIDC 免密，首次登录自动建空间）', 'OFFLINE', 'http://168.168.9.3:18185/', 'weknora-cps', '{"icon":"knowledge","sortNo":90,"probeUrl":"http://168.168.9.3:18185/","capacityModels":["DeepSeekV41-Flash","Qwen3-Embedding-8B","Qwen3-Reranker-8B"],"capacitySlots":0}');
    add_agent('koma', '视频摘要', '视频与音频', '视频摘要、字幕与关键帧（首次使用需在 Gitea 确认一次授权）', 'OFFLINE', 'https://168.168.9.3:14307/', 'gitea-cps', '{"icon":"video","sortNo":95,"probeUrl":"https://168.168.9.3:14307/","capacityModels":["Qwen3-ASR-1.7B","DeepSeekV41-Flash"],"capacitySlots":0}');
END;
/
COMMIT;
