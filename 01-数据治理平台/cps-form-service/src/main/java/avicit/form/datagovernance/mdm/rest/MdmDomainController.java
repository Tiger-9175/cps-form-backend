package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.mdm.entity.MdmAttributeDef;
import avicit.form.datagovernance.mdm.entity.MdmCodeRule;
import avicit.form.datagovernance.mdm.entity.MdmDomain;
import avicit.form.datagovernance.mdm.entity.MdmSourceView;
import avicit.form.datagovernance.mdm.service.MdmDomainService;
import avicit.form.datagovernance.mdm.service.MdmSourceViewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MDM 主数据域管理 Controller
 *
 * <p>路由前缀：/api/form/mdm
 * 覆盖：域 CRUD、属性定义、编码规则、源视图嵌套查询</p>
 *
 * @since 2026-08-07
 */
@RestController
@RequestMapping("/api/form/mdm")
public class MdmDomainController {

    private static final Logger log = LoggerFactory.getLogger(MdmDomainController.class);

    @Autowired
    private MdmDomainService domainService;

    @Autowired
    private MdmSourceViewService sourceViewService;

    // ==================== 域管理 ====================

    @GetMapping("/domains")
    public ApiResponse<?> listDomains(@RequestParam(required = false) String keyword) {
        try {
            List<MdmDomain> list = domainService.listDomains(keyword);
            return ApiResponse.success(list);
        } catch (Exception e) {
            log.error("查询域列表失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @GetMapping("/domains/{id}")
    public ApiResponse<?> getDomain(@PathVariable Long id) {
        try {
            MdmDomain domain = domainService.getDomainById(id);
            if (domain == null) {
                return ApiResponse.fail("域不存在");
            }
            List<MdmAttributeDef> attributes = domainService.getAttributesByDomainId(id);
            MdmCodeRule codeRule = domainService.getCodeRuleByDomainId(id);
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("domain", domain);
            detail.put("attributes", attributes);
            detail.put("codeRule", codeRule);
            return ApiResponse.success(detail);
        } catch (Exception e) {
            log.error("查询域详情失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/domains")
    public ApiResponse<?> createDomain(@RequestBody MdmDomain domain) {
        try {
            domainService.createDomain(domain);
            return ApiResponse.success(domain, "创建成功");
        } catch (Exception e) {
            log.error("创建域失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/domains/{id}")
    public ApiResponse<?> updateDomain(@PathVariable Long id, @RequestBody MdmDomain domain) {
        try {
            domain.setId(id);
            domainService.updateDomain(domain);
            return ApiResponse.success(domain, "更新成功");
        } catch (Exception e) {
            log.error("更新域失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @DeleteMapping("/domains/{id}")
    public ApiResponse<?> deleteDomain(@PathVariable Long id) {
        try {
            domainService.deleteDomain(id);
            return ApiResponse.success(null, "删除成功");
        } catch (Exception e) {
            log.error("删除域失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 属性管理 ====================

    @GetMapping("/domains/{domainId}/attributes")
    public ApiResponse<?> getAttributes(@PathVariable Long domainId) {
        try {
            List<MdmAttributeDef> list = domainService.getAttributesByDomainId(domainId);
            return ApiResponse.success(list);
        } catch (Exception e) {
            log.error("查询属性列表失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/domains/{domainId}/attributes")
    public ApiResponse<?> createAttribute(@PathVariable Long domainId, @RequestBody MdmAttributeDef attr) {
        try {
            attr.setDomainId(domainId);
            domainService.createAttribute(attr);
            return ApiResponse.success(attr, "创建成功");
        } catch (Exception e) {
            log.error("创建属性失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/attributes/{id}")
    public ApiResponse<?> updateAttribute(@PathVariable Long id, @RequestBody MdmAttributeDef attr) {
        try {
            attr.setId(id);
            domainService.updateAttribute(attr);
            return ApiResponse.success(attr, "更新成功");
        } catch (Exception e) {
            log.error("更新属性失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @DeleteMapping("/attributes/{id}")
    public ApiResponse<?> deleteAttribute(@PathVariable Long id) {
        try {
            domainService.deleteAttribute(id);
            return ApiResponse.success(null, "删除成功");
        } catch (Exception e) {
            log.error("删除属性失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/domains/{domainId}/import-attributes")
    public ApiResponse<?> importAttributes(@PathVariable Long domainId,
                                           @RequestBody(required = false) Map<String, Object> body) {
        try {
            Long metaTableId = null;
            if (body != null && body.get("metaTableId") != null) {
                metaTableId = Long.valueOf(String.valueOf(body.get("metaTableId")));
            }
            int count = domainService.importAttributesFromMetaTable(domainId, metaTableId);
            return ApiResponse.success(count, "属性导入成功");
        } catch (Exception e) {
            log.error("导入元数据表字段到属性定义失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/attributes/{id}/sort")
    public ApiResponse<?> updateAttributeSort(@PathVariable Long id, @RequestParam Integer sortOrder) {
        try {
            domainService.updateAttributeSort(id, sortOrder);
            return ApiResponse.success(null, "排序更新成功");
        } catch (Exception e) {
            log.error("更新属性排序失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 编码规则管理 ====================

    @GetMapping("/domains/{domainId}/code-rule")
    public ApiResponse<?> getCodeRule(@PathVariable Long domainId) {
        try {
            MdmCodeRule rule = domainService.getCodeRuleByDomainId(domainId);
            return ApiResponse.success(rule);
        } catch (Exception e) {
            log.error("查询编码规则失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/domains/{domainId}/code-rule")
    public ApiResponse<?> saveCodeRule(@PathVariable Long domainId, @RequestBody MdmCodeRule rule) {
        try {
            rule.setDomainId(domainId);
            domainService.saveCodeRule(rule);
            return ApiResponse.success(rule, "保存成功");
        } catch (Exception e) {
            log.error("保存编码规则失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/code-rules/{id}")
    public ApiResponse<?> updateCodeRule(@PathVariable Long id, @RequestBody MdmCodeRule rule) {
        try {
            rule.setId(id);
            domainService.updateCodeRule(rule);
            return ApiResponse.success(rule, "更新成功");
        } catch (Exception e) {
            log.error("更新编码规则失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/code-rules/preview")
    public ApiResponse<?> previewCode(@RequestBody Map<String, Object> params) {
        try {
            String preview = domainService.previewCode(params);
            return ApiResponse.success(preview, "预览成功");
        } catch (Exception e) {
            log.error("预览编码规则失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/domains/{domainId}/generate-code")
    public ApiResponse<?> generateCode(@PathVariable Long domainId) {
        try {
            // 2026-11-23：改为返回完整编码（按 rulePattern 拼装前缀/日期/序号），
            // 原先调 generateNextCode 只返回流水号数字，配置的前缀与日期全部丢失。
            String code = domainService.generateCode(domainId);
            return ApiResponse.success(code, "编码生成成功");
        } catch (Exception e) {
            log.error("生成编码失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 源视图（嵌套查询） ====================

    @GetMapping("/domains/{domainId}/source-view")
    public ApiResponse<?> getSourceView(@PathVariable Long domainId) {
        try {
            List<MdmSourceView> views = sourceViewService.listSourceViewsByDomain(domainId);
            MdmSourceView view = (views != null && !views.isEmpty()) ? views.get(0) : null;
            return ApiResponse.success(view);
        } catch (Exception e) {
            log.error("查询源视图失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }
}
