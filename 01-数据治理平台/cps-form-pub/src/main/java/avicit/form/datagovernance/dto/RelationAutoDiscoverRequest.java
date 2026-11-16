package avicit.form.datagovernance.dto;

import java.util.List;

/**
 * 关系自动发现 - 请求 DTO
 *
 * <p>用于 POST /api/form/relation/auto-discover 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class RelationAutoDiscoverRequest {

    /** 扫描模式: all/multi/cross */
    private String scanMode;
    /** 置信度阈值（默认 0.7） */
    private Double confidenceThreshold;
    /** 表空间列表（multi 模式用） */
    private List<String> tablespaces;

    public String getScanMode() { return scanMode; }
    public void setScanMode(String scanMode) { this.scanMode = scanMode; }

    public Double getConfidenceThreshold() { return confidenceThreshold; }
    public void setConfidenceThreshold(Double confidenceThreshold) { this.confidenceThreshold = confidenceThreshold; }

    public List<String> getTablespaces() { return tablespaces; }
    public void setTablespaces(List<String> tablespaces) { this.tablespaces = tablespaces; }
}
