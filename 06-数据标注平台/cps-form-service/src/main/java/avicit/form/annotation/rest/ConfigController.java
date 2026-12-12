package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台配置与健康检查：枚举码表集中下发，前端不硬编码状态文案。
 */
@RestController
@RequestMapping("/api/form/annotation")
public class ConfigController {

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("status", "UP");
        data.put("service", "cps-form-annotation");
        data.put("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        return ApiResponse.success(data, "OK");
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> config() {
        Map<String, Object> cfg = new LinkedHashMap<String, Object>();

        List<Map<String, String>> dataTypes = new ArrayList<Map<String, String>>();
        dataTypes.add(option("IMAGE", "图片", "picture"));
        dataTypes.add(option("TEXT", "文本", "file-text"));
        dataTypes.add(option("AUDIO", "音频", "audio"));
        dataTypes.add(option("VIDEO", "视频", "video-camera"));
        dataTypes.add(option("DOC", "文档", "file-pdf"));
        cfg.put("dataTypes", dataTypes);

        List<Map<String, String>> taskTypes = new ArrayList<Map<String, String>>();
        taskTypes.add(option3("BBOX", "目标框选", "IMAGE"));
        taskTypes.add(option3("SEG", "多边形分割", "IMAGE"));
        taskTypes.add(option3("CLS", "分类标注", "TEXT"));
        taskTypes.add(option3("NER", "实体标注", "TEXT"));
        taskTypes.add(option3("TRANSCRIPT", "语音转写", "AUDIO"));
        taskTypes.add(option3("FRAME_TAG", "视频帧标签", "VIDEO"));
        taskTypes.add(option3("FORM", "表单字段抽取", "DOC"));
        cfg.put("taskTypes", taskTypes);

        cfg.put("difficulties", Arrays.asList(
                statusOption("EASY", "简单", "green"),
                statusOption("NORMAL", "普通", "blue"),
                statusOption("HARD", "困难", "orange")));

        cfg.put("taskStatus", Arrays.asList(
                statusOption("DRAFT", "草稿", "default"),
                statusOption("PUBLISHED", "招募中", "blue"),
                statusOption("IN_PROGRESS", "标注中", "processing"),
                statusOption("QC", "质检中", "purple"),
                statusOption("COMPLETED", "已完成", "success"),
                statusOption("CLOSED", "已关闭", "default")));

        cfg.put("itemStatus", Arrays.asList(
                statusOption("PENDING", "待领取", "default"),
                statusOption("CLAIMED", "已领取", "blue"),
                statusOption("ANNOTATING", "标注中", "processing"),
                statusOption("SUBMITTED", "待质检", "purple"),
                statusOption("QC_PASSED", "质检通过", "cyan"),
                statusOption("QC_REJECTED", "已驳回", "red"),
                statusOption("ACCEPTED", "已验收", "success")));

        cfg.put("changeTypes", Arrays.asList(
                statusOption("EARN", "任务获得", "green"),
                statusOption("DEDUCT", "扣减", "red"),
                statusOption("SETTLE", "结算发放", "blue"),
                statusOption("ADJUST", "人工调整", "default")));

        cfg.put("levels", Arrays.asList(
                statusOption("BRONZE", "青铜标注员", "default"),
                statusOption("SILVER", "白银标注员", "blue"),
                statusOption("GOLD", "黄金标注员", "gold")));

        cfg.put("issueTypes", Arrays.asList("漏标", "错标", "框选不准", "分类错误", "文本错误", "其他"));

        return ApiResponse.success(cfg);
    }

    private Map<String, String> option(String code, String name, String icon) {
        Map<String, String> item = new LinkedHashMap<String, String>();
        item.put("code", code);
        item.put("name", name);
        item.put("icon", icon);
        return item;
    }

    private Map<String, String> option3(String code, String name, String dataType) {
        Map<String, String> item = new LinkedHashMap<String, String>();
        item.put("code", code);
        item.put("name", name);
        item.put("dataType", dataType);
        return item;
    }

    private Map<String, String> statusOption(String code, String name, String color) {
        Map<String, String> item = new LinkedHashMap<String, String>();
        item.put("code", code);
        item.put("name", name);
        item.put("color", color);
        return item;
    }
}
