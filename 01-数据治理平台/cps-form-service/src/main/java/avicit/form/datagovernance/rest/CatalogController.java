package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.service.CatalogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据资产目录聚合控制器
 * 提供资产目录的统计概览、热门排行、标签云等聚合查询
 * 注意：搜索(getList)、详情(getDetail)、业务域树 均复用已有 TableBusinessMetaController / BusinessDomainController
 *
 * @since V3.2.0
 */
@RestController
@RequestMapping("/api/form/catalog")
public class CatalogController {

    @Autowired
    private CatalogService catalogService;

    /**
     * 获取热门表 TOP N（默认 20）
     */
    @GetMapping("/popular")
    public Object popular(@RequestParam(defaultValue = "20") int limit) {
        return catalogService.getPopularTables(limit);
    }

    /**
     * 获取资产统计概览
     */
    @GetMapping("/stats")
    public Object stats() {
        return catalogService.getStats();
    }

    /**
     * 获取标签云（所有已用的业务标签及频次）
     */
    @GetMapping("/tags")
    public Object tags() {
        return catalogService.getTags();
    }

    /**
     * 记录一次浏览/预览访问（供前端异步调用，用于热度统计）
     */
    @PostMapping("/record-access")
    public Object recordAccess(@RequestParam String tableName,
                               @RequestParam String userName,
                               @RequestParam(defaultValue = "VIEW") String accessType) {
        catalogService.recordAccess(tableName, userName, accessType);
        return "ok";
    }
}

