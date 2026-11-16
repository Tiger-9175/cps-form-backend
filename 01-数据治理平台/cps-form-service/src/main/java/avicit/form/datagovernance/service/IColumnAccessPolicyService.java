package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.ColumnAccessPolicy;
import avicit.form.datagovernance.common.PageResult;
import java.util.List;

public interface IColumnAccessPolicyService extends IService<ColumnAccessPolicy> {

    PageResult<ColumnAccessPolicy> pageByTable(String tableName, int pageNum, int pageSize);
}
