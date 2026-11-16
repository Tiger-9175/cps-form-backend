package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.ComplianceItemMapping;
import avicit.form.datagovernance.common.PageResult;
import java.util.List;

public interface IComplianceItemMappingService extends IService<ComplianceItemMapping> {

    PageResult<ComplianceItemMapping> pageByRequirementId(Long requirementId, int pageNum, int pageSize);

    int batchSave(List<ComplianceItemMapping> list);
}
