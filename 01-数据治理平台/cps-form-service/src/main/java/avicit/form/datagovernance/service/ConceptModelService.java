package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ConceptModelMapper;
import avicit.form.datagovernance.dao.ConceptEntityMapper;
import avicit.form.datagovernance.dao.ConceptRelationMapper;
import avicit.form.datagovernance.dao.LogicalTableMapper;
import avicit.form.datagovernance.entity.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Objects;

@Service

@DS("lcqd")
public class ConceptModelService extends BaseServiceImpl<ConceptModelMapper, ConceptModel> implements IConceptModelService {

    @Autowired
    private ConceptEntityMapper conceptEntityMapper;
    @Autowired
    private ConceptRelationMapper conceptRelationMapper;
    @Autowired
    private ILogicalModelService logicalModelService;
    @Autowired
    private LogicalTableMapper logicalTableMapper;

    @Override
    public List<ConceptModel> findByCondition(String keyword, String subjectArea, String status) {
        return baseMapper.findByCondition(keyword, subjectArea, status);
    }

    @Override
    @Transactional(readOnly = true)
    public ConceptModel getDetail(Long id) {
        ConceptModel model = baseMapper.selectById(id);
        if (model == null) return null;
        model.setEntities(conceptEntityMapper.findByModelId(id));
        model.setRelations(conceptRelationMapper.findByModelId(id));
        return model;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long deriveToLogical(Long conceptModelId, String logicalModelName, String layerCode, String createdBy) {
        ConceptModel conceptModel = baseMapper.selectById(conceptModelId);
        if (conceptModel == null) {
            throw new RuntimeException("概念模型不存在: " + conceptModelId);
        }

        // 逻辑模型名称唯一性校验（MODEL_NAME 存在唯一约束，重名会触发 ORA-00001）
        if (logicalModelService.existsByName(logicalModelName)) {
            throw new DataGovernanceException("逻辑模型名称「" + logicalModelName + "」已存在，请修改名称后重试");
        }

        // 创建逻辑模型
        LogicalModel logicalModel = new LogicalModel();
        logicalModel.setModelName(logicalModelName);
        logicalModel.setConceptModelId(conceptModelId);
        logicalModel.setConceptModelName(conceptModel.getModelName());
        logicalModel.setLayerCode(layerCode);
        logicalModel.setBusinessDomainId(conceptModel.getBusinessDomainId());
        logicalModel.setBusinessDomainName(conceptModel.getBusinessDomainName());
        logicalModel.setStatus("DRAFT");
        logicalModel.setNormalizationLevel("3NF");
        logicalModel.setCreateBy(createdBy);
        logicalModelService.save(logicalModel);

        // 派生实体为逻辑表
        List<ConceptEntity> entities = conceptEntityMapper.findByModelId(conceptModelId);
        for (ConceptEntity entity : entities) {
            LogicalTable table = new LogicalTable();
            table.setModelId(logicalModel.getId());
            table.setSourceEntityId(entity.getId());
            table.setSourceEntityName(entity.getEntityName());
            table.setTableName(entity.getEntityCode() != null ? entity.getEntityCode().toLowerCase() : "table_" + entity.getId());
            table.setTableAlias(entity.getEntityName());
            table.setSortOrder(entity.getSortOrder());
            table.setCreateBy(createdBy);
            logicalTableMapper.insert(table);
        }

        return logicalModel.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveEntity(ConceptEntity entity) {
        // 默认排序号
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        if (entity.getCreateBy() == null || entity.getCreateBy().isEmpty()) {
            entity.setCreateBy("admin");
        }
        conceptEntityMapper.insert(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateEntity(ConceptEntity entity) {
        if (entity.getUpdateBy() == null || entity.getUpdateBy().isEmpty()) {
            entity.setUpdateBy("admin");
        }
        conceptEntityMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEntity(Long entityId) {
        conceptEntityMapper.deleteById(entityId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRelation(ConceptRelation relation) {
        if (relation.getCreateBy() == null || relation.getCreateBy().isEmpty()) {
            relation.setCreateBy("admin");
        }
        validateRelationDuplicate(relation, null);
        conceptRelationMapper.insert(relation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRelation(ConceptRelation relation) {
        if (relation.getUpdateBy() == null || relation.getUpdateBy().isEmpty()) {
            relation.setUpdateBy("admin");
        }
        // 编辑时排除自身，校验新语义是否与其他关系重复
        validateRelationDuplicate(relation, relation.getId());
        conceptRelationMapper.updateById(relation);
    }

    /**
     * 关系重复性校验（遵循 ER 概念建模规范）
     *
     * <p>规则：</p>
     * <ul>
     *   <li>同一实体对（无向，A→B 与 B→A 视为同一对）下，同名关系视为完全重复 —— 阻断</li>
     *   <li>同一实体对均未命名时，同基数类型视为重复 —— 阻断</li>
     *   <li>同一实体对存在不同名称/语义的多个关系 —— 允许（经典 ER 支持实体对间多种语义关系，
     *       如 员工-部门 间的「属于」(1:N) 与「负责」(1:1)）</li>
     *   <li>自关联（递归关系）—— 允许（ER 概念模型的合法构件，如「员工 管理 员工」）；
     *       环（A-B-C-A）在概念层合法，环约束属于物理层外键/级联删除的关注点，此处不做限制</li>
     * </ul>
     *
     * @param relation 待保存的关系
     * @param excludeId 编辑场景下需排除的自身关系ID（新增时为 null）
     */
    private void validateRelationDuplicate(ConceptRelation relation, Long excludeId) {
        List<ConceptRelation> existing = conceptRelationMapper.findByModelId(relation.getModelId());
        String newName = relation.getRelationName() == null ? "" : relation.getRelationName().trim();
        for (ConceptRelation r : existing) {
            if (excludeId != null && excludeId.equals(r.getId())) {
                continue;
            }
            boolean samePair =
                    (Objects.equals(r.getSourceEntityId(), relation.getSourceEntityId())
                            && Objects.equals(r.getTargetEntityId(), relation.getTargetEntityId()))
                    || (Objects.equals(r.getSourceEntityId(), relation.getTargetEntityId())
                            && Objects.equals(r.getTargetEntityId(), relation.getSourceEntityId()));
            if (!samePair) {
                continue;
            }
            String rName = r.getRelationName() == null ? "" : r.getRelationName().trim();
            if (!newName.isEmpty() && newName.equals(rName)) {
                throw new DataGovernanceException("该实体对已存在同名关系「" + rName + "」，请勿重复添加");
            }
            if (newName.isEmpty() && rName.isEmpty() && Objects.equals(r.getRelationType(), relation.getRelationType())) {
                throw new DataGovernanceException("该实体对已存在同类型的未命名关系，请填写关系名称或更换关系类型");
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRelation(Long relationId) {
        conceptRelationMapper.deleteById(relationId);
    }
}
