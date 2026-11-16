package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.LogicalModel;
import avicit.form.datagovernance.entity.LogicalTable;
import avicit.form.datagovernance.entity.LogicalField;
import avicit.form.datagovernance.entity.LogicalTag;
import java.util.List;

public interface ILogicalModelService extends IService<LogicalModel> {
    /** 条件查询 */
    List<LogicalModel> findByCondition(String keyword, String layerCode, Long conceptModelId, String status);
    /** 判断指定名称的逻辑模型是否已存在（忽略大小写） */
    boolean existsByName(String modelName);
    /** 获取模型详情（含表、字段、关系、标签） */
    LogicalModel getDetail(Long id);
    /** 派生为物理模型 */
    Long deriveToPhysical(Long logicalModelId, String physicalModelName, String createdBy);

    /** 创建逻辑表 */
    LogicalTable createTable(LogicalTable table);
    /** 更新逻辑表 */
    void updateTable(LogicalTable table);
    /** 删除逻辑表（含关联字段、标签） */
    void deleteTable(Long tableId);
    /** 批量保存逻辑字段（先删后插） */
    void saveFields(Long tableId, List<LogicalField> fields);
    /** 批量保存逻辑标签（先删后插） */
    void saveTags(Long tableId, List<LogicalTag> tags);
}
