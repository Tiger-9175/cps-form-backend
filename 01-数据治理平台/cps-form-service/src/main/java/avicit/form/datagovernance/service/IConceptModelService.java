package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.entity.ConceptEntity;
import avicit.form.datagovernance.entity.ConceptModel;
import avicit.form.datagovernance.entity.ConceptRelation;
import java.util.List;

public interface IConceptModelService extends IService<ConceptModel> {
    /** 条件查询 */
    List<ConceptModel> findByCondition(String keyword, String subjectArea, String status);
    /** 获取模型详情（含实体和关系） */
    ConceptModel getDetail(Long id);
    /** 派生为逻辑模型 */
    Long deriveToLogical(Long conceptModelId, String logicalModelName, String layerCode, String createdBy);
    /** 保存概念实体 */
    void saveEntity(ConceptEntity entity);
    /** 更新概念实体 */
    void updateEntity(ConceptEntity entity);
    /** 删除概念实体 */
    void deleteEntity(Long entityId);
    /** 保存概念关系 */
    void saveRelation(ConceptRelation relation);
    /** 更新概念关系 */
    void updateRelation(ConceptRelation relation);
    /** 删除概念关系 */
    void deleteRelation(Long relationId);
}
