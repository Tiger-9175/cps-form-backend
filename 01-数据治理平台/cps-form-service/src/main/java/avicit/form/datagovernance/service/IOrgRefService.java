package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.OrgTreeNodeVO;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 组织架构引用服务接口
 */
public interface IOrgRefService {

    List<Map<String, Object>> getDepartments();

    List<Map<String, Object>> getOfficesByDept(String deptCode);

    List<Map<String, Object>> getSectionsByOffice(String officeCode);

    List<OrgTreeNodeVO> buildOrgTree();

    String getOrgName(String orgCode);

    String getOrgPath(String orgCode);

    Set<String> resolveOrgCodes(String orgCode, String orgLevel);
}
