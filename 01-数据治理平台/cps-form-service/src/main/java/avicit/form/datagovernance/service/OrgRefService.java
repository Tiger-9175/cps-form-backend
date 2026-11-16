package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.OrgTreeNodeVO;
import avicit.form.datagovernance.dao.OrgRefDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 组织架构引用服务（只读 V_HR_ORG_REF）
 * <p>
 * 组织数据由DBA通过JOB从HR系统同步，本服务只读不写。
 * 提供组织树构建、子组织递归查找、多级组织解析等能力。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.5.0
 */
@Service
@DS("lcqd")
public class OrgRefService implements IOrgRefService {

    private static final Logger log = LoggerFactory.getLogger(OrgRefService.class);

    @Autowired
    private OrgRefDao orgRefDao;

    /**
     * 获取有效的部门列表（orgType=DEPT）
     */
    @Cacheable("orgDepts")
    public List<Map<String, Object>> getDepartments() {
        return orgRefDao.findByLevel("DEPT");
    }

    /**
     * 获取指定部门下的办所列表
     */
    public List<Map<String, Object>> getOfficesByDept(String deptCode) {
        return orgRefDao.findChildren(deptCode).stream()
            .filter(m -> "OFFICE".equals(m.get("orgType")))
            .collect(Collectors.toList());
    }

    /**
     * 获取指定办所下的科室列表
     */
    public List<Map<String, Object>> getSectionsByOffice(String officeCode) {
        return orgRefDao.findChildren(officeCode).stream()
            .filter(m -> "SECTION".equals(m.get("orgType")))
            .collect(Collectors.toList());
    }

    /**
     * 构建完整组织树（部门→办所→科室）
     */
    public List<OrgTreeNodeVO> buildOrgTree() {
        List<Map<String, Object>> allOrgs = orgRefDao.findAllActive();
        if (allOrgs == null || allOrgs.isEmpty()) {
            return Collections.emptyList();
        }

        // 按 parentCode 分组
        Map<String, List<Map<String, Object>>> childrenMap = new HashMap<>();
        for (Map<String, Object> org : allOrgs) {
            String parentCode = (String) org.get("parentCode");
            childrenMap.computeIfAbsent(parentCode, k -> new ArrayList<>()).add(org);
        }

        // 找到根节点（parentCode 为 null 的 DEPT）
        List<Map<String, Object>> roots = allOrgs.stream()
            .filter(m -> m.get("parentCode") == null)
            .collect(Collectors.toList());

        return roots.stream()
            .map(root -> buildNode(root, childrenMap))
            .collect(Collectors.toList());
    }

    private OrgTreeNodeVO buildNode(Map<String, Object> orgData,
                                     Map<String, List<Map<String, Object>>> childrenMap) {
        OrgTreeNodeVO node = new OrgTreeNodeVO();
        node.setOrgCode((String) orgData.get("orgCode"));
        node.setOrgName((String) orgData.get("orgName"));
        node.setOrgType((String) orgData.get("orgType"));
        node.setOrgTypeLabel(getTypeLabel((String) orgData.get("orgType")));
        node.setOrgPath((String) orgData.get("orgPath"));

        List<Map<String, Object>> childList = childrenMap.get(orgData.get("orgCode"));
        if (childList != null && !childList.isEmpty()) {
            node.setChildren(childList.stream()
                .map(child -> buildNode(child, childrenMap))
                .collect(Collectors.toList()));
        }
        return node;
    }

    /**
     * 根据组织编码查找组织名称（快照冗余写入时使用）
     */
    public String getOrgName(String orgCode) {
        if (orgCode == null) return null;
        Map<String, Object> org = orgRefDao.findByOrgCode(orgCode);
        return org != null ? (String) org.get("orgName") : orgCode;
    }

    /**
     * 根据组织编码查找组织路径
     */
    public String getOrgPath(String orgCode) {
        if (orgCode == null) return null;
        Map<String, Object> org = orgRefDao.findByOrgCode(orgCode);
        return org != null ? (String) org.get("orgPath") : orgCode;
    }

    /**
     * 递归解析某组织下的所有子组织编码（含自身）
     * 用于评分计算时确定表的归属范围
     */
    public Set<String> resolveOrgCodes(String orgCode, String orgLevel) {
        if (orgCode == null) return Collections.emptySet();
        Set<String> codes = new HashSet<>();
        collectChildCodes(orgCode, codes);
        return codes;
    }

    private void collectChildCodes(String parentCode, Set<String> result) {
        result.add(parentCode);
        List<Map<String, Object>> children = orgRefDao.findChildren(parentCode);
        if (children != null) {
            for (Map<String, Object> child : children) {
                collectChildCodes((String) child.get("orgCode"), result);
            }
        }
    }

    private String getTypeLabel(String type) {
        switch (type != null ? type : "") {
            case "DEPT":    return "部门";
            case "OFFICE":  return "办所";
            case "SECTION": return "科室";
            default:        return type;
        }
    }
}
