package avicit.form.dataproduct.common.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 标注协作 V2 题型字典（唯一数据源）。
 *
 * <p>数据库统一保存编码（如 BBOX/SEG/FORM），前端与接口统一展示中文名称；
 * 与前端 utils/dpTaskTypes.js 中的 TASK_TYPE_META 保持一一对应。</p>
 */
public final class DpTaskTypeDict {

    private static final Map<String, String> NAMES = new LinkedHashMap<String, String>();

    static {
        NAMES.put("BBOX", "目标框选");
        NAMES.put("SEG", "多边形分割");
        NAMES.put("CLS", "分类标注");
        NAMES.put("NER", "实体抽取");
        NAMES.put("TRANSCRIPT", "语音转写");
        NAMES.put("FRAME_TAG", "视频帧标签");
        NAMES.put("FORM", "表单抽取");
        NAMES.put("QA_PAIR", "问答对");
        NAMES.put("CITATION", "引用标注");
        NAMES.put("RELEVANCE", "相关性分级");
        NAMES.put("PREFERENCE", "偏好对");
        NAMES.put("MULTI_TURN", "多轮对话");
        NAMES.put("TOOL_TRACE", "工具轨迹");
        NAMES.put("SAFETY", "安全/拒答");
        // 兼容历史扩展题型（不在标准新建下拉中，但允许展示已有数据）
        NAMES.put("KEYPOINT", "关键点标注");
    }

    private DpTaskTypeDict() {
    }

    public static boolean contains(String code) {
        return code != null && NAMES.containsKey(code);
    }

    public static String nameOf(String code) {
        return NAMES.get(code);
    }

    public static Map<String, String> all() {
        return Collections.unmodifiableMap(NAMES);
    }
}
