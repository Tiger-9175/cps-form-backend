package avicit.form.dataproduct.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.util.DpTaskTypeDict;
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
        taskTypes.add(taskType("BBOX", "IMAGE"));
        taskTypes.add(taskType("SEG", "IMAGE"));
        taskTypes.add(taskType("CLS", "TEXT"));
        taskTypes.add(taskType("NER", "TEXT"));
        taskTypes.add(taskType("TRANSCRIPT", "AUDIO"));
        taskTypes.add(taskType("FRAME_TAG", "VIDEO"));
        taskTypes.add(taskType("FORM", "DOC"));
        taskTypes.add(taskType("QA_PAIR", "TEXT"));
        taskTypes.add(taskType("CITATION", "TEXT"));
        taskTypes.add(taskType("RELEVANCE", "TEXT"));
        taskTypes.add(taskType("PREFERENCE", "TEXT"));
        taskTypes.add(taskType("MULTI_TURN", "TEXT"));
        taskTypes.add(taskType("TOOL_TRACE", "TEXT"));
        taskTypes.add(taskType("SAFETY", "TEXT"));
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

    private Map<String, String> taskType(String code, String dataType) {
        return item(code, DpTaskTypeDict.nameOf(code), dataType);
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
