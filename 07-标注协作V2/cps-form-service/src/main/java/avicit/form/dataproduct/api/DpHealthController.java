package avicit.form.dataproduct.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 数据标注平台 V2 健康检查。
 */
@RestController
@RequestMapping("/api/form/dp")
public class DpHealthController {

    @GetMapping("/health")
    public DpApiResponse<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("module", "dataproduct");
        data.put("version", "0.0.1-B1");
        data.put("status", "UP");
        data.put("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        return DpApiResponse.success(data);
    }
}
