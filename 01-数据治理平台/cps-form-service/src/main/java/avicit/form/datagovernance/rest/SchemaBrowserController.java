package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.ISchemaBrowserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/form/schema")
public class SchemaBrowserController {

    @Autowired
    private ISchemaBrowserService schemaBrowserService;

    /**
     * 获取 Schema 树（按层级展示表空间/表/字段）
     */
    @GetMapping("/tree")
    public ApiResponse<List<Map<String, Object>>> getSchemaTree(
            @RequestParam(required = false) String keyword) {
        return ApiResponse.success(schemaBrowserService.getSchemaTree(keyword));
    }

    /**
     * 获取表结构详情（字段列表）
     */
    @GetMapping("/table/{tableName}")
    public ApiResponse<List<Map<String, Object>>> getColumnList(
            @PathVariable String tableName,
            @RequestParam(required = false) String tablespace) {
        return ApiResponse.success(schemaBrowserService.getColumnList(tableName, tablespace));
    }

    /**
     * 获取索引列表
     */
    @GetMapping("/indexes/{tableName}")
    public ApiResponse<List<Map<String, Object>>> getIndexList(
            @PathVariable String tableName) {
        return ApiResponse.success(schemaBrowserService.getIndexList(tableName));
    }

    /**
     * 获取治理边界内所有物理表对应的真实表空间映射（tableName → tablespace）
     *
     * <p>数据流向地图「表空间」维度下拉框与节点分组的唯一事实来源，
     * 替代原先用 ownerDept/domainName 混淆表空间的错误做法。</p>
     */
    @GetMapping("/tables-tablespaces")
    public ApiResponse<List<Map<String, Object>>> getAllTablesWithTablespace() {
        return ApiResponse.success(schemaBrowserService.getAllTablesWithTablespace());
    }

    /**
     * 批量获取全库字段（按表分组），替代首屏 N+1 循环调用 /table/{tableName}。
     *
     * <p>仅返回字段基本信息；单表详情（含 PK/FK 标注）仍走 /table/{tableName}。</p>
     */
    @GetMapping("/columns-batch")
    public ApiResponse<List<Map<String, Object>>> getColumnsBatch(
            @RequestParam(required = false) String tablespace) {
        return ApiResponse.success(schemaBrowserService.getAllColumnsGroupedByTable(tablespace));
    }

    /**
     * 获取全量字段锚点（物理字段身份唯一事实来源）
     */
    @GetMapping("/anchors")
    public ApiResponse<List<Map<String, Object>>> getAllFieldAnchors() {
        return ApiResponse.success(schemaBrowserService.getAllFieldAnchors());
    }

    /**
     * 轻量查询指定表空间下的表名列表（关系配置模块专用，不做 PK/FK 关联）
     *
     * <p>GET /api/form/schema/table-names?tablespace=xxx</p>
     */
    @GetMapping("/table-names")
    public ApiResponse<List<Map<String, Object>>> getTableNames(
            @RequestParam String tablespace) {
        return ApiResponse.success(schemaBrowserService.getTableNamesByTablespace(tablespace));
    }

    /**
     * 轻量查询指定表的字段名列表（关系配置模块专用，不查约束表）
     *
     * <p>GET /api/form/schema/column-names?tableName=&amp;tablespace=xxx</p>
     */
    @GetMapping("/column-names")
    public ApiResponse<List<Map<String, Object>>> getColumnNames(
            @RequestParam String tableName,
            @RequestParam String tablespace) {
        return ApiResponse.success(schemaBrowserService.getColumnNamesByTable(tableName, tablespace));
    }

    /**
     * 按关键词 + 表空间搜索表（表下拉远程搜索，最多 50 条）
     *
     * <p>GET /api/form/schema/search-tables?keyword=&amp;tablespace=xxx</p>
     */
    @GetMapping("/search-tables")
    public ApiResponse<List<Map<String, Object>>> searchTables(
            @RequestParam String keyword,
            @RequestParam(required = false) String tablespace) {
        return ApiResponse.success(schemaBrowserService.searchTablesByKeyword(keyword, tablespace));
    }

    /**
     * 轻量获取每张表的主键列/外键数/字段数摘要（元数据工作区首屏，不含逐列明细）
     *
     * <p>GET /api/form/schema/table-summaries?tablespace=xxx</p>
     */
    @GetMapping("/table-summaries")
    public ApiResponse<List<Map<String, Object>>> getTableSummaries(
            @RequestParam(required = false) String tablespace) {
        return ApiResponse.success(schemaBrowserService.getTableSummaries(tablespace));
    }
}
