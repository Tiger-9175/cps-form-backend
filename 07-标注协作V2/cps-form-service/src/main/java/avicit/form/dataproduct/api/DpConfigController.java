package avicit.form.dataproduct.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据标注平台 V2 配置字典。
 *
 * <p>题型/模态不建数据库 CHECK，由本接口下发给前端，新增类型只改注册表。</p>
 */
@RestController
@RequestMapping("/api/form/dp")
public class DpConfigController {

    @GetMapping("/config")
    public DpApiResponse<Map<String, Object>> config() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();

        List<Map<String, String>> dataTypes = new ArrayList<Map<String, String>>();
        dataTypes.add(item("IMAGE", "图片", null));
        dataTypes.add(item("TEXT", "文本", null));
        dataTypes.add(item("AUDIO", "音频", null));
        dataTypes.add(item("VIDEO", "视频", null));
        dataTypes.add(item("DOC", "文档", null));
        data.put("dataTypes", dataTypes);

        List<Map<String, String>> taskTypes = new ArrayList<Map<String, String>>();
        taskTypes.add(item("BBOX", "目标框选", "IMAGE"));
        taskTypes.add(item("SEG", "多边形分割", "IMAGE"));
        taskTypes.add(item("CLS", "分类标注", "TEXT"));
        taskTypes.add(item("NER", "实体标注", "TEXT"));
        taskTypes.add(item("TRANSCRIPT", "语音转写", "AUDIO"));
        taskTypes.add(item("FRAME_TAG", "视频帧标签", "VIDEO"));
        taskTypes.add(item("FORM", "表单字段抽取", "DOC"));
        taskTypes.add(item("QA_PAIR", "问答对", "TEXT"));
        taskTypes.add(item("CITATION", "引用标注", "TEXT"));
        taskTypes.add(item("RELEVANCE", "相关性分级", "TEXT"));
        taskTypes.add(item("PREFERENCE", "偏好对", "TEXT"));
        taskTypes.add(item("MULTI_TURN", "多轮对话", "TEXT"));
        taskTypes.add(item("TOOL_TRACE", "工具轨迹", "TEXT"));
        taskTypes.add(item("SAFETY", "安全/拒答", "TEXT"));
        data.put("taskTypes", taskTypes);

        Map<String, Object> statuses = new LinkedHashMap<String, Object>();
        statuses.put("task", list("DRAFT", "PUBLISHED", "IN_PROGRESS", "COMPLETED", "CLOSED"));
        statuses.put("workItem", list("PENDING", "CLAIMED", "IN_PROGRESS", "SUBMITTED",
                "QC_PASSED", "QC_REJECTED", "ACCEPTED"));
        statuses.put("submission", list("SUBMITTED", "APPROVED", "REJECTED"));
        statuses.put("release", list("DRAFT", "BUILT", "PUBLISHED", "DEPRECATED"));
        statuses.put("evalRun", list("PENDING", "RUNNING", "COMPLETED", "FAILED"));
        data.put("statuses", statuses);

        return DpApiResponse.success(data);
    }

    private Map<String, String> item(String code, String name, String dataType) {
        Map<String, String> item = new LinkedHashMap<String, String>();
        item.put("code", code);
        item.put("name", name);
        if (dataType != null) {
            item.put("dataType", dataType);
        }
        return item;
    }

    private List<String> list(String... values) {
        List<String> result = new ArrayList<String>();
        for (String value : values) {
            result.add(value);
        }
        return result;
    }
}
