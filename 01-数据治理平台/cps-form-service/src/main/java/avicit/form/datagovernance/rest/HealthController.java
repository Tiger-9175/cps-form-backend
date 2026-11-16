package avicit.form.datagovernance.rest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查端点。
 *
 * <p>用于 Kubernetes/负载均衡器等基础设施的存活探针和就绪探针。
 * 当前返回应用运行状态，后续可扩展数据库/外部服务连通性检查。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@RestController
public class HealthController {

    /**
     * 存活探针 — 证明应用进程存活。
     */
    @GetMapping("/api/form/dg-health")
    public Map<String, Object> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "UP");
        result.put("timestamp", System.currentTimeMillis());
        return result;
    }

    /**
     * 就绪探针 — 证明应用可接受请求。
     * 后续可加入 DB 连通性检查。
     */
    @GetMapping("/api/form/dg-health/ready")
    public Map<String, Object> ready() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "READY");
        result.put("timestamp", System.currentTimeMillis());
        return result;
    }
}
