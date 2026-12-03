package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.*;
import avicit.form.datagovernance.entity.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service

@DS("lcqd")
public class LogicalModelService extends BaseServiceImpl<LogicalModelMapper, LogicalModel> implements ILogicalModelService {

    @Autowired
    private LogicalTableMapper logicalTableMapper;
    @Autowired
    private LogicalFieldMapper logicalFieldMapper;
    @Autowired
    private LogicalRelationMapper logicalRelationMapper;
    @Autowired
    private LogicalTagMapper logicalTagMapper;
    @Autowired
    private ModelDesignDao modelDesignDao;
    @Autowired
    private ModelTableTagMapper modelTableTagMapper;

    @Override
    public List<LogicalModel> findByCondition(String keyword, String layerCode, Long conceptModelId, String status) {
        return baseMapper.findByCondition(keyword, layerCode, conceptModelId, status);
    }

    @Override
    public boolean existsByName(String modelName) {
        if (modelName == null || modelName.trim().isEmpty()) {
            return false;
        }
        return baseMapper.countByName(modelName.trim()) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public LogicalModel getDetail(Long id) {
        LogicalModel model = baseMapper.selectById(id);
        if (model == null) return null;

        List<LogicalTable> tables = logicalTableMapper.findByModelId(id);
        for (LogicalTable table : tables) {
            table.setFields(logicalFieldMapper.findByTableId(table.getId()));
            table.setTags(logicalTagMapper.findByTableId(table.getId()));
        }
        model.setTables(tables);
        model.setRelations(logicalRelationMapper.findByModelId(id));
        return model;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long deriveToPhysical(Long logicalModelId, String physicalModelName, String createdBy) {
        LogicalModel logicalModel = baseMapper.selectById(logicalModelId);
        if (logicalModel == null) {
            throw new RuntimeException("逻辑模型不存在: " + logicalModelId);
        }

        // 1. 创建物理模型（复用 ModelDesign）
        ModelDesign physicalModel = new ModelDesign();
        physicalModel.setModelName(physicalModelName);
        physicalModel.setModelDesc("由「" + logicalModel.getModelName() + "」派生的物理模型");
        physicalModel.setLayerCode(logicalModel.getLayerCode());
        physicalModel.setBusinessDomainId(logicalModel.getBusinessDomainId());
        physicalModel.setBusinessDomainName(logicalModel.getBusinessDomainName());
        physicalModel.setConceptModelId(logicalModel.getConceptModelId());
        physicalModel.setLogicalModelId(logicalModelId);
        physicalModel.setLogicalModelName(logicalModel.getModelName());
        physicalModel.setModelType("PHYSICAL");
        physicalModel.setStatus("DRAFT");
        physicalModel.setCreatedBy(createdBy);
        physicalModel.setCurrentVersion(0);
        modelDesignDao.insert(physicalModel);

        // 2. 遍历逻辑表，派生物理表
        List<LogicalTable> logicalTables = logicalTableMapper.findByModelId(logicalModelId);
        for (LogicalTable logicalTable : logicalTables) {
            ModelTable modelTable = new ModelTable();
            modelTable.setModelId(physicalModel.getId());
            modelTable.setTableName(logicalTable.getTableName());
            modelTable.setTableAlias(logicalTable.getTableAlias());
            modelTable.setTableDesc(logicalTable.getDescription());
            modelTable.setSortOrder(logicalTable.getSortOrder());
            modelTable.setSourceTableId(logicalTable.getId());
            modelDesignDao.insertTable(modelTable);

            // 携带逻辑表的设计态标签（BUSINESS/TECHNICAL 等）到物理表标签
            carryLogicalTagsToPhysical(logicalTable.getId(), modelTable.getId());

            // 3. 遍历逻辑字段，按类型映射规则派生物理字段
            List<LogicalField> logicalFields = logicalFieldMapper.findByTableId(logicalTable.getId());
            for (LogicalField logicalField : logicalFields) {
                ModelField modelField = new ModelField();
                modelField.setTableId(modelTable.getId());
                modelField.setFieldName(logicalField.getFieldName());
                modelField.setFieldComment(logicalField.getFieldAlias());
                modelField.setIsNullable(logicalField.getIsNullable());
                modelField.setIsPk(logicalField.getIsPrimaryKey());
                modelField.setSortOrder(logicalField.getSortOrder());
                // 记录来源逻辑字段ID（用于物理侧字段锁定）与锚点
                modelField.setSourceFieldId(logicalField.getId());
                modelField.setAnchorKey(logicalField.getAnchorKey());
                mapAbstractToOracleType(logicalField, modelField);
                modelDesignDao.insertField(modelField);
            }
        }

        return physicalModel.getId();
    }

    /**
     * 携带逻辑表的设计态标签到物理表标签（DM_MODEL_TAG）。
     *
     * <p>保证「逻辑建模」阶段为表配置的业务/技术等标签在派生为物理模型后不丢失，
     * 后续物理模型发布时再统一回写到元数据工作台（DG_TABLE_BUSINESS_META）。</p>
     */
    private void carryLogicalTagsToPhysical(Long logicalTableId, Long modelTableId) {
        List<LogicalTag> logicalTags = logicalTagMapper.findByTableId(logicalTableId);
        if (logicalTags == null || logicalTags.isEmpty()) {
            return;
        }
        List<ModelTableTag> modelTags = new ArrayList<>();
        int sort = 1;
        for (LogicalTag lt : logicalTags) {
            ModelTableTag mt = new ModelTableTag();
            mt.setTableId(modelTableId);
            mt.setTagType(lt.getTagType());
            mt.setTagCode(lt.getTagCode());
            mt.setTagName(lt.getTagName());
            mt.setTagColor(lt.getTagColor());
            mt.setSortOrder(sort++);
            modelTags.add(mt);
        }
        modelTableTagMapper.batchInsert(modelTags);
    }

    /**
     * 抽象数据类型 → Oracle 物理类型映射
     * STRING→VARCHAR2(255), TEXT→CLOB, INTEGER→NUMBER(10),
     * DECIMAL→NUMBER(15,2), BOOLEAN→NUMBER(1), DATE→DATE,
     * TIMESTAMP→TIMESTAMP, BINARY→BLOB
     */
    private void mapAbstractToOracleType(LogicalField logicalField, ModelField modelField) {
        String abstractType = logicalField.getAbstractType();
        if (abstractType == null || abstractType.isEmpty()) {
            modelField.setFieldType("VARCHAR2");
            modelField.setFieldLength(255);
            return;
        }
        switch (abstractType.toUpperCase()) {
            case "STRING":
                modelField.setFieldType("VARCHAR2");
                modelField.setFieldLength(logicalField.getFieldLength() != null ? logicalField.getFieldLength() : 255);
                break;
            case "TEXT":
                modelField.setFieldType("CLOB");
                break;
            case "INTEGER":
                modelField.setFieldType("NUMBER");
                modelField.setFieldLength(10);
                modelField.setFieldScale(0);
                break;
            case "DECIMAL":
                modelField.setFieldType("NUMBER");
                modelField.setFieldLength(15);
                modelField.setFieldScale(2);
                break;
            case "BOOLEAN":
                modelField.setFieldType("NUMBER");
                modelField.setFieldLength(1);
                modelField.setFieldScale(0);
                break;
            case "DATE":
                modelField.setFieldType("DATE");
                break;
            case "TIMESTAMP":
                modelField.setFieldType("TIMESTAMP");
                break;
            case "BINARY":
                modelField.setFieldType("BLOB");
                break;
            default:
                modelField.setFieldType("VARCHAR2");
                modelField.setFieldLength(255);
                break;
        }
    }

    // ====== 逻辑表 / 字段 / 标签 CRUD ======

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LogicalTable createTable(LogicalTable table) {
        if (table.getSortOrder() == null) {
            table.setSortOrder(0);
        }
        logicalTableMapper.insert(table);
        return table;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTable(LogicalTable table) {
        logicalTableMapper.updateById(table);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTable(Long tableId) {
        // 先删除关联字段和标签
        logicalFieldMapper.deleteByTableId(tableId);
        logicalTagMapper.deleteByTableId(tableId);
        // 再删除表
        logicalTableMapper.deleteById(tableId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveFields(Long tableId, List<LogicalField> fields) {
        // 先删除旧字段
        logicalFieldMapper.deleteByTableId(tableId);
        // 设置 tableId 和 sortOrder
        if (fields != null && !fields.isEmpty()) {
            for (int i = 0; i < fields.size(); i++) {
                fields.get(i).setTableId(tableId);
                fields.get(i).setSortOrder(i + 1);
            }
            logicalFieldMapper.batchInsert(fields);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveTags(Long tableId, List<LogicalTag> tags) {
        // 先删除旧标签
        logicalTagMapper.deleteByTableId(tableId);
        // 批量插入新标签
        if (tags != null && !tags.isEmpty()) {
            for (int i = 0; i < tags.size(); i++) {
                tags.get(i).setTableId(tableId);
                tags.get(i).setSortOrder(i + 1);
            }
            logicalTagMapper.batchInsert(tags);
        }
    }
}
