package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.TableGrowthCollectRequest;
import avicit.form.datagovernance.entity.TableGrowth;
import avicit.form.datagovernance.service.TableGrowthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 数据量趋势预警控制器
 * 提供快照采集、趋势查询、高增长预警等 REST 接口
 */
@RestController
@RequestMapping("/api/form/growth")
public class TableGrowthController {

    @Autowired
    private TableGrowthService tableGrowthService;

    /**
     * 手动采集数据量快照
     */
    @PostMapping("/collect")
    public ApiResponse<Map<String, Object>> collect(@RequestBody @Valid TableGrowthCollectRequest request) {
        // operator 未传时默认 SYSTEM
        String operator = request.getOperator() != null ? request.getOperator() : "SYSTEM";
        return ApiResponse.success(tableGrowthService.collectSnapshot(operator));
    }

    /**
     * 查询指定表的增长趋势
     */
    @GetMapping("/trend")
    public ApiResponse<List<TableGrowth>> trend(@RequestParam String tableName,
                                                         @RequestParam(defaultValue = "12") int limit) {
        return ApiResponse.success(tableGrowthService.getTrend(tableName, limit));
    }

    /**
     * 查询高增长表（周增长超过阈值）
     */
    @GetMapping("/high-growth")
    public ApiResponse<List<TableGrowth>> highGrowth(@RequestParam(defaultValue = "10") double threshold,
                                                              @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.success(tableGrowthService.getHighGrowth(threshold, limit));
    }

    /**
     * 查询最近一次快照信息
     */
    @GetMapping("/latest")
    public ApiResponse<TableGrowth> latest() {
        return ApiResponse.success(tableGrowthService.getLatestSnapshot());
    }
}
