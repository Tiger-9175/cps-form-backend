package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dao.*;
import avicit.form.datagovernance.entity.*;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据建模平台核心服务
 *
 * <p>阶段2 核心，提供：
 * <ul>
 *   <li>模型 CRUD — 创建/编辑/删除/查询模型</li>
 *   <li>表/字段设计 — 在模型下管理表和字段</li>
 *   <li>分层规范校验 — 基于 WAREHOUSE_LAYER_CONFIG 校验命名/注释/分区/主键</li>
 *   <li>流向合规校验 — 基于 WAREHOUSE_FLOW_RULE 校验源表→目标层流向</li>
 *   <li>DDL 生成 — 从模型表/字段自动生成 CREATE TABLE 语句</li>
 *   <li>发布流程 — 校验→快照→DDL→版本号→入库</li>
 *   <li>版本管理 — 保留每次发布的完整快照和 DDL</li>
 * </ul></p>
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
@Service
@DS("lcqd")
public class ModelDesignService {

    private static final Logger log = LoggerFactory.getLogger(ModelDesignService.class);

    @Autowired
    private ModelDesignDao modelDesignDao;

    @Autowired
    private WarehouseLayerConfigDao layerConfigDao;

    @Autowired
    private WarehouseFlowRuleDao flowRuleDao;

    @Autowired
    private WarehouseLineageDao lineageDao;

    @Autowired
    private ModelTableTagMapper modelTableTagMapper;

    @Autowired
    private TableBusinessMetaService tableBusinessMetaService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 发布时落地物理表的业务 schema（与元数据工作台监控 schema 保持一致） */
    @Value("${datagov.monitor-owner:LCQD}")
    private String targetSchema;

    // ====== 模型 CRUD ======

    public List<ModelDesign> findAll(String keyword, String layerCode, String status) {
        return modelDesignDao.findAll(keyword, layerCode, status);
    }

    public ModelDesign findById(Long id) {
        ModelDesign model = modelDesignDao.findById(id);
        if (model != null) {
            model.setTables(getTablesWithFields(model.getId()));
        }
        return model;
    }

    @Transactional
    public ModelDesign create(ModelDesign model, String createdBy) {
        if (modelDesignDao.countByName(model.getModelName()) > 0) {
            throw new RuntimeException("模型名称已存在：" + model.getModelName());
        }
        model.setStatus("DRAFT");
        model.setCreatedBy(createdBy);
        modelDesignDao.insert(model);
        log.info("创建模型成功: {} (ID={})", model.getModelName(), model.getId());
        return model;
    }

    @Transactional
    public void update(ModelDesign model) {
        modelDesignDao.update(model);
        log.info("更新模型: ID={}", model.getId());
    }

    @Transactional
    public void delete(Long id) {
        modelDesignDao.delete(id);
        log.info("删除模型: ID={}", id);
    }

    // ====== 表/字段管理 ======

    public List<ModelTable> getTablesWithFields(Long modelId) {
        List<ModelTable> tables = modelDesignDao.findTablesByModelId(modelId);
        for (ModelTable t : tables) {
            t.setFields(modelDesignDao.findFieldsByTableId(t.getId()));
        }
        return tables;
    }

    @Transactional
    public ModelTable addTable(ModelTable table) {
        modelDesignDao.insertTable(table);
        return table;
    }

    @Transactional
    public void updateTable(ModelTable table) {
        modelDesignDao.updateTable(table);
    }

    @Transactional
    public void deleteTable(Long tableId) {
        modelDesignDao.deleteFieldsByTableId(tableId);
        modelDesignDao.deleteTable(tableId);
    }

    @Transactional
    public ModelField addField(ModelField field) {
        validateField(field, -1);
        modelDesignDao.insertField(field);
        return field;
    }

    @Transactional
    public void updateField(ModelField field) {
        modelDesignDao.updateField(field);
    }

    @Transactional
    public void deleteField(Long fieldId) {
        modelDesignDao.deleteField(fieldId);
    }

    @Transactional
    public void saveFields(Long tableId, List<ModelField> fields) {
        if (fields == null || fields.isEmpty()) {
            throw new DataGovernanceException("请先添加字段再保存");
        }
        // 字段名校验 + 表内去重（大小写不敏感）
        java.util.Set<String> seen = new java.util.HashSet<>();
        java.util.regex.Pattern namePattern = java.util.regex.Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
        for (int i = 0; i < fields.size(); i++) {
            ModelField f = fields.get(i);
            int rowNo = i + 1;
            validateField(f, rowNo);
            String name = f.getFieldName().trim();
            if (name.length() > 64) {
                throw new DataGovernanceException("第 " + rowNo + " 行：字段名长度不能超过 64 个字符");
            }
            if (!namePattern.matcher(name).matches()) {
                throw new DataGovernanceException("第 " + rowNo + " 行：字段名只能包含字母、数字、下划线，且不能以数字开头");
            }
            String key = name.toUpperCase();
            if (seen.contains(key)) {
                throw new DataGovernanceException("第 " + rowNo + " 行：字段名 [" + name + "] 重复，请修改后再保存");
            }
            seen.add(key);
            // 外键完整性校验
            if (f.getFkTargetTable() != null && !f.getFkTargetTable().trim().isEmpty()) {
                String fkTable = f.getFkTargetTable().trim();
                if (!fkTable.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                    throw new DataGovernanceException("第 " + rowNo + " 行：外键目标表名不合法：" + fkTable);
                }
                String fkCol = f.getFkTargetColumn() == null ? "" : f.getFkTargetColumn().trim();
                if (fkCol.isEmpty() || !fkCol.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                    throw new DataGovernanceException("第 " + rowNo + " 行：字段 [" + name + "] 配置了外键，必须选择外键引用的目标字段");
                }
            }
        }
        modelDesignDao.deleteFieldsByTableId(tableId);
        for (int i = 0; i < fields.size(); i++) {
            fields.get(i).setTableId(tableId);
            fields.get(i).setSortOrder(i + 1);
        }
        // Oracle 不支持分号拼接多条 INSERT，逐条插入（selectKey 每次取序列）
        for (ModelField field : fields) {
            modelDesignDao.insertField(field);
        }
    }

    /**
     * 单字段参数校验，失败抛 DataGovernanceException。
     * @param field 字段
     * @param rowNo 展示用的行号，传 -1 时不显示"第X行"前缀
     */
    private void validateField(ModelField field, int rowNo) {
        if (field == null) {
            throw new DataGovernanceException("字段数据不能为空");
        }
        String prefix = rowNo > 0 ? "第 " + rowNo + " 行：" : "";
        if (field.getFieldName() == null || field.getFieldName().trim().isEmpty()) {
            throw new DataGovernanceException(prefix + "字段名必填");
        }
        if (field.getFieldLength() != null) {
            if (field.getFieldLength() < 0) {
                throw new DataGovernanceException(prefix + "字段长度必须大于等于 0");
            }
        }
        if (field.getFieldScale() != null) {
            if (field.getFieldScale() < 0) {
                throw new DataGovernanceException(prefix + "字段精度必须大于等于 0");
            }
        }
    }

    // ====== 物理表标签管理 ======

    /**
     * 查询物理表的设计态标签列表
     *
     * @param tableId 物理表ID
     * @return 标签列表（按 sortOrder 升序）
     */
    public List<ModelTableTag> getTags(Long tableId) {
        return modelTableTagMapper.findByTableId(tableId);
    }

    /**
     * 批量保存物理表标签（先删后插）
     *
     * @param tableId 物理表ID
     * @param tags    标签列表（tableId 和 sortOrder 由方法内部覆写）
     */
    @Transactional
    public void saveTags(Long tableId, List<ModelTableTag> tags) {
        modelTableTagMapper.deleteByTableId(tableId);
        if (tags != null && !tags.isEmpty()) {
            for (int i = 0; i < tags.size(); i++) {
                tags.get(i).setTableId(tableId);
                tags.get(i).setSortOrder(i + 1);
            }
            modelTableTagMapper.batchInsert(tags);
        }
    }

    // ====== 分层规范校验 ======

    /**
     * 校验模型表设计是否符合分层规范
     *
     * @param modelId 模型ID
     * @return 校验结果（多项问题的列表）
     */
    public List<ValidationIssue> validateModel(Long modelId) {
        List<ValidationIssue> issues = new ArrayList<>();

        ModelDesign model = modelDesignDao.findById(modelId);
        if (model == null) {
            issues.add(new ValidationIssue("ERROR", "模型不存在", ""));
            return issues;
        }

        WarehouseLayerConfig config = layerConfigDao.findByCode(model.getLayerCode());
        if (config == null) {
            issues.add(new ValidationIssue("ERROR", "分层配置不存在: " + model.getLayerCode(), ""));
            return issues;
        }

        List<ModelTable> tables = modelDesignDao.findTablesByModelId(modelId);
        // 加载全部分层配置，用于按表名前缀推断每张表实际所属的分层
        List<WarehouseLayerConfig> allConfigs = layerConfigDao.findAll();

        // 1. 表名前缀校验
        for (ModelTable table : tables) {
            // 派生场景下一个物理模型可能混合多个分层的表（如 dim_ 维度表 + dwd_ 明细表），
            // 因此按表名前缀定位该表真正的分层规范，匹配不到时回退到模型分层。
            WarehouseLayerConfig tableConfig = resolveTableConfig(table.getTableName(), allConfigs, config);

            if (tableConfig.getTablePrefix() != null && !tableConfig.getTablePrefix().isEmpty()
                    && !table.getTableName().toLowerCase().startsWith(tableConfig.getTablePrefix().toLowerCase())) {
                issues.add(new ValidationIssue("ERROR",
                        "表 [" + table.getTableName() + "] 命名不规范：缺少前缀 " + tableConfig.getTablePrefix(),
                        "table:" + table.getId()));
            }
            // 2. 表描述必填校验
            if (tableConfig.getRequireComment() != null && tableConfig.getRequireComment() == 1) {
                if (table.getTableAlias() == null || table.getTableAlias().trim().isEmpty()) {
                    issues.add(new ValidationIssue("WARN",
                            "表 [" + table.getTableName() + "] 缺少中文名（表注释必填）",
                            "table:" + table.getId()));
                }
            }

            // 3. 字段级校验
            List<ModelField> fields = modelDesignDao.findFieldsByTableId(table.getId());
            if (fields.isEmpty()) {
                issues.add(new ValidationIssue("ERROR",
                        "表 [" + table.getTableName() + "] 没有定义任何字段",
                        "table:" + table.getId()));
                continue;
            }

            boolean hasPk = false;
            for (ModelField field : fields) {
                if (field.getIsPk() != null && field.getIsPk() == 1) hasPk = true;
                // 字段注释必填
                if (tableConfig.getRequireFieldComment() != null && tableConfig.getRequireFieldComment() == 1) {
                    if (field.getFieldComment() == null || field.getFieldComment().trim().isEmpty()) {
                        issues.add(new ValidationIssue("WARN",
                                "表 [" + table.getTableName() + "] 字段 [" + field.getFieldName() + "] 缺少注释",
                                "field:" + field.getId()));
                    }
                }
            }
            // 主键必填
            if (tableConfig.getRequirePrimaryKey() != null && tableConfig.getRequirePrimaryKey() == 1 && !hasPk) {
                issues.add(new ValidationIssue("ERROR",
                        "表 [" + table.getTableName() + "] 缺少主键定义",
                        "table:" + table.getId()));
            }
        }

        return issues;
    }

    /**
     * 根据表名前缀推断该表实际所属的分层规范配置。
     * <p>遍历全部分层配置，找到表名匹配其前缀的配置；若都不匹配则回退到模型默认分层。</p>
     *
     * @param tableName  表名
     * @param allConfigs 全部分层配置
     * @param fallback   模型默认分层配置
     * @return 该表应使用的分层规范配置
     */
    private WarehouseLayerConfig resolveTableConfig(String tableName, List<WarehouseLayerConfig> allConfigs, WarehouseLayerConfig fallback) {
        if (tableName != null && allConfigs != null) {
            String lower = tableName.toLowerCase();
            for (WarehouseLayerConfig c : allConfigs) {
                String prefix = c.getTablePrefix();
                if (prefix != null && !prefix.isEmpty() && lower.startsWith(prefix.toLowerCase())) {
                    return c;
                }
            }
        }
        return fallback;
    }

    /**
     * 流向合规校验：检查模型源表→目标层是否合法
     *
     * @param modelId 模型ID
     * @return 校验结果
     */
    public List<ValidationIssue> validateFlow(Long modelId) {
        List<ValidationIssue> issues = new ArrayList<>();

        ModelDesign model = modelDesignDao.findById(modelId);
        if (model == null || model.getSourceTables() == null || model.getSourceTables().isEmpty()) {
            return issues; // 没有源表，跳过流向校验
        }

        WarehouseLayerConfig config = layerConfigDao.findByCode(model.getLayerCode());
        if (config == null) return issues;

        try {
            JSONArray sources = JSON.parseArray(model.getSourceTables());
            for (int i = 0; i < sources.size(); i++) {
                JSONObject src = sources.getJSONObject(i);
                String sourceLayer = src.getString("layerCode");
                if (sourceLayer == null) continue;

                WarehouseFlowRule rule = flowRuleDao.findByLayers(sourceLayer, model.getLayerCode());
                if (rule == null) {
                    issues.add(new ValidationIssue("REVIEW",
                            "未知流向: " + sourceLayer + " → " + model.getLayerCode() + "，建议人工确认",
                            "flow:" + sourceLayer + "→" + model.getLayerCode()));
                } else if ("DENY".equals(rule.getRuleType())) {
                    issues.add(new ValidationIssue("ERROR",
                            "禁止流向: " + sourceLayer + " → " + model.getLayerCode() + " (逆向依赖)",
                            "flow:" + sourceLayer + "→" + model.getLayerCode()));
                } else if ("REVIEW".equals(rule.getRuleType())) {
                    issues.add(new ValidationIssue("WARN",
                            "需评审流向: " + sourceLayer + " → " + model.getLayerCode() + " (跨层引用)",
                            "flow:" + sourceLayer + "→" + model.getLayerCode()));
                }
            }
        } catch (Exception e) {
            log.warn("流向校验 JSON 解析失败: {}", e.getMessage());
        }

        return issues;
    }

    // ====== DDL 生成 ======

    /**
     * 为模型生成 DDL
     *
     * @param modelId 模型ID
     * @return 生成的 DDL 语句
     */
    public String generateDDL(Long modelId) {
        ModelDesign model = modelDesignDao.findById(modelId);
        if (model == null) return "-- 模型不存在 --";

        List<ModelTable> tables = modelDesignDao.findTablesByModelId(modelId);
        WarehouseLayerConfig config = layerConfigDao.findByCode(model.getLayerCode());

        StringBuilder ddl = new StringBuilder();
        ddl.append("-- ========================================\n");
        ddl.append("-- 模型: ").append(model.getModelName()).append("\n");
        ddl.append("-- 分层: ").append(model.getLayerCode()).append("\n");
        ddl.append("-- 生成时间: ").append(new java.util.Date()).append("\n");
        ddl.append("-- ========================================\n\n");

        for (ModelTable table : tables) {
            List<ModelField> fields = modelDesignDao.findFieldsByTableId(table.getId());
            if (fields.isEmpty()) continue;

            ddl.append("CREATE TABLE ").append(table.getTableName()).append(" (\n");

            // 字段定义
            List<String> pkCols = new ArrayList<>();
            List<String> fkStmts = new ArrayList<>();
            for (int i = 0; i < fields.size(); i++) {
                ModelField f = fields.get(i);
                StringBuilder colDef = new StringBuilder("    ");
                colDef.append(f.getFieldName()).append(" ").append(f.getFieldType());

                if (f.getFieldLength() != null && f.getFieldLength() > 0) {
                    if ("NUMBER".equalsIgnoreCase(f.getFieldType()) && f.getFieldScale() != null && f.getFieldScale() > 0) {
                        colDef.append("(").append(f.getFieldLength()).append(",").append(f.getFieldScale()).append(")");
                    } else if (!"DATE".equalsIgnoreCase(f.getFieldType()) && !"CLOB".equalsIgnoreCase(f.getFieldType())) {
                        colDef.append("(").append(f.getFieldLength()).append(")");
                    }
                }

                if (f.getIsNullable() != null && f.getIsNullable() == 0) {
                    colDef.append(" NOT NULL");
                }

                if (f.getDefaultValue() != null && !f.getDefaultValue().isEmpty()) {
                    colDef.append(" DEFAULT ").append(f.getDefaultValue());
                }

                if (i < fields.size() - 1) colDef.append(",");

                if (f.getFieldComment() != null && !f.getFieldComment().isEmpty()) {
                    colDef.append(" -- ").append(f.getFieldComment());
                }

                ddl.append(colDef).append("\n");

                if (f.getIsPk() != null && f.getIsPk() == 1) {
                    pkCols.add(f.getFieldName());
                }

                // 真实外键：配置了外键目标表的字段生成 FOREIGN KEY 约束（PLSQL 等价能力）
                if (f.getFkTargetTable() != null && !f.getFkTargetTable().trim().isEmpty()) {
                    String col = f.getFieldName().trim().toUpperCase();
                    String ref = resolveFkReference(table.getTableName(), f, tables);
                    if (ref != null) {
                        fkStmts.add("    ,CONSTRAINT FK_" + table.getTableName().toUpperCase() + "_"
                                + col + " FOREIGN KEY (" + col + ") REFERENCES " + ref);
                    }
                }
            }

            // 主键
            if (!pkCols.isEmpty()) {
                ddl.append("    ,CONSTRAINT PK_").append(table.getTableName())
                    .append(" PRIMARY KEY (").append(String.join(", ", pkCols)).append(")\n");
            }

            // 外键约束
            if (!fkStmts.isEmpty()) {
                ddl.append(String.join("\n", fkStmts)).append("\n");
            }

            ddl.append(")");

            // 表空间
            String ts = table.getTablespace();
            if (ts != null && !ts.trim().isEmpty()) {
                ddl.append(" TABLESPACE ").append(ts.trim().toUpperCase());
            }

            // 表注释
            if (table.getTableAlias() != null && !table.getTableAlias().isEmpty()) {
                ddl.append("\nCOMMENT ON TABLE ").append(table.getTableName())
                    .append(" IS '").append(table.getTableAlias()).append("';");
            }

            // 分区
            if (config != null && config.getRequirePartition() != null && config.getRequirePartition() == 1
                    && table.getPartitionCol() != null) {
                ddl.append("\n-- 分区定义：PARTITIONED BY (").append(table.getPartitionCol()).append(" DATE)");
            }

            ddl.append("\n\n");
        }

        return ddl.toString();
    }

    /**
     * 将模型中设计好的表真正落地为 Oracle 物理表（发布时调用）。
     *
     * <p>采用"存在则先删除再重建"的幂等策略，保证重新发布后物理表与设计态一致。
     * 表名/字段名/字段类型在此处做白名单校验，防止 DDL 注入。</p>
     */
    private void applyPhysicalDDL(Long modelId) {
        String schema = (targetSchema == null || targetSchema.trim().isEmpty())
                ? "LCQD" : targetSchema.trim().toUpperCase();
        List<ModelTable> tables = modelDesignDao.findTablesByModelId(modelId);
        for (ModelTable table : tables) {
            String tableName = table.getTableName();
            if (tableName == null || !tableName.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                throw new DataGovernanceException("表名不合法：" + tableName);
            }
            List<ModelField> fields = modelDesignDao.findFieldsByTableId(table.getId());
            if (fields.isEmpty()) {
                continue;
            }
            String fullName = schema + "." + tableName.toUpperCase();

            // 表空间：可空，空则沿用 schema 默认表空间（不写 TABLESPACE 子句）
            String tablespace = resolveTablespace(table.getTablespace());

            // 幂等：已存在则先删除（DROP TABLE 为 DDL，Oracle 隐式提交）
            Integer cnt = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ? AND TABLE_NAME = ?",
                    Integer.class, schema, tableName.toUpperCase());
            if (cnt != null && cnt > 0) {
                jdbcTemplate.execute("DROP TABLE " + fullName);
            }

            // 构造 CREATE TABLE
            StringBuilder ddl = new StringBuilder("CREATE TABLE ").append(fullName).append(" (\n");
            List<String> pkCols = new ArrayList<>();
            for (int i = 0; i < fields.size(); i++) {
                ModelField f = fields.get(i);
                String fieldName = f.getFieldName();
                String fieldType = f.getFieldType();
                if (fieldName == null || !fieldName.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                    throw new DataGovernanceException("字段名不合法：" + fieldName);
                }
                if (fieldType == null || !fieldType.matches("[A-Za-z0-9_]+")) {
                    throw new DataGovernanceException("字段类型不合法：" + fieldType);
                }
                String defaultValue = f.getDefaultValue();
                if (defaultValue != null && (defaultValue.contains(";") || defaultValue.contains("--")
                        || defaultValue.contains("/*"))) {
                    throw new DataGovernanceException("字段默认值不合法：" + defaultValue);
                }

                ddl.append("    ").append(fieldName).append(" ").append(fieldType);
                if (f.getFieldLength() != null && f.getFieldLength() > 0) {
                    if ("NUMBER".equalsIgnoreCase(fieldType) && f.getFieldScale() != null && f.getFieldScale() > 0) {
                        ddl.append("(").append(f.getFieldLength()).append(",").append(f.getFieldScale()).append(")");
                    } else if (!"DATE".equalsIgnoreCase(fieldType) && !"CLOB".equalsIgnoreCase(fieldType)) {
                        ddl.append("(").append(f.getFieldLength()).append(")");
                    }
                }
                if (f.getIsNullable() != null && f.getIsNullable() == 0) {
                    ddl.append(" NOT NULL");
                }
                if (defaultValue != null && !defaultValue.isEmpty()) {
                    ddl.append(" DEFAULT ").append(defaultValue);
                }
                if (f.getIsPk() != null && f.getIsPk() == 1) {
                    pkCols.add(fieldName);
                }
                if (i < fields.size() - 1) {
                    ddl.append(",");
                }
                ddl.append("\n");
            }
            if (!pkCols.isEmpty()) {
                ddl.append("    ,CONSTRAINT PK_").append(tableName.toUpperCase())
                        .append(" PRIMARY KEY (").append(String.join(", ", pkCols)).append(")\n");
            }
            ddl.append(")");
            if (tablespace != null && !tablespace.isEmpty()) {
                ddl.append(" TABLESPACE ").append(tablespace);
            }
            jdbcTemplate.execute(ddl.toString());

            // 表注释
            if (table.getTableAlias() != null && !table.getTableAlias().trim().isEmpty()) {
                jdbcTemplate.execute("COMMENT ON TABLE " + fullName + " IS '"
                        + table.getTableAlias().replace("'", "''") + "'");
            }
            // 字段注释
            for (ModelField f : fields) {
                if (f.getFieldComment() != null && !f.getFieldComment().trim().isEmpty()) {
                    jdbcTemplate.execute("COMMENT ON COLUMN " + fullName + "." + f.getFieldName()
                            + " IS '" + f.getFieldComment().replace("'", "''") + "'");
                }
            }
            log.info("物理表落地成功: {}", fullName);
        }

        // Phase 2: 外键约束（两阶段建表规避子表先于父表、跨 schema 的创建顺序问题）
        // 素材全部表已建成后，再统一 ALTER TABLE ADD CONSTRAINT FOREIGN KEY。
        for (ModelTable table : tables) {
            String tableName = table.getTableName();
            if (tableName == null || !tableName.matches("[A-Za-z_][A-Za-z0-9_]*")) continue;
            List<ModelField> fields = modelDesignDao.findFieldsByTableId(table.getId());
            if (fields.isEmpty()) continue;
            String fullName = schema + "." + tableName.toUpperCase();
            for (ModelField f : fields) {
                if (f.getFkTargetTable() == null || f.getFkTargetTable().trim().isEmpty()) continue;
                String fkCol = f.getFieldName();
                if (fkCol == null || !fkCol.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                    throw new DataGovernanceException("外键字段名不合法: " + fkCol);
                }
                String target = f.getFkTargetTable().trim().toUpperCase();
                String targetCol = f.getFkTargetColumn() == null ? "" : f.getFkTargetColumn().trim().toUpperCase();
                String owner = resolveFkOwner(target, tables);
                // 前置校验：被引用列必须是被引用表的唯一键/主键列（Oracle FK 硬性要求，PLSQL 同理），
                // 将原始 ORA-02270 转成清晰的中文提示。
                Integer refKeyCnt = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM all_constraints c " +
                        "JOIN all_cons_columns cc ON c.owner = cc.owner AND c.constraint_name = cc.constraint_name AND c.table_name = cc.table_name " +
                        "WHERE c.constraint_type IN ('P','U') AND c.owner = ? AND cc.table_name = ? AND cc.column_name = ?",
                        Integer.class, owner, target, targetCol);
                if (refKeyCnt == null || refKeyCnt == 0) {
                    throw new DataGovernanceException("字段 [" + fkCol + "] 的外键引用目标 " + owner + "." + target
                            + "(" + targetCol + ") 不是该表的唯一键/主键列，Oracle 不允许创建该外键（PLSQL 同理）。"
                            + "请将外键目标指向被引用表的主键或唯一键列。");
                }
                String ref = resolveFkReference(tableName, f, tables);
                String constraintName = "FK_" + tableName.toUpperCase() + "_" + fkCol.toUpperCase();
                // 幂等：约束已存在则跳过
                Integer exists = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM ALL_CONSTRAINTS WHERE OWNER = ? AND CONSTRAINT_NAME = ?",
                        Integer.class, schema, constraintName);
                if (exists == null || exists == 0) {
                    jdbcTemplate.execute("ALTER TABLE " + fullName + " ADD CONSTRAINT " + constraintName
                            + " FOREIGN KEY (" + fkCol + ") REFERENCES " + ref);
                    log.info("外键约束落地成功: {}.{}", fullName, constraintName);
                }
            }
        }
    }

    /**
     * 解析并校验物理建表目标表空间。
     *
     * <p>返回空串表示沿用 schema 默认表空间（不追加 TABLESPACE 子句）；
     * 非空则转大写并做标识符白名单校验，防止 DDL 注入。</p>
     */
    private String resolveTablespace(String tablespace) {
        if (tablespace == null || tablespace.trim().isEmpty()) {
            return "";
        }
        String ts = tablespace.trim().toUpperCase();
        if (!ts.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new DataGovernanceException("表空间名不合法：" + ts);
        }
        return ts;
    }

    /**
     * 解析外键引用目标的完整限定名（owner.table）。
     *
     * <p>JDBC 会话默认 schema 是 DATA_GOVERNANCE，并非部署 schema（LCQD），因此外键引用
     * 必须始终带 owner 前缀，否则 Oracle 会在会话 schema 中裸表名解析导致 ORA-00942。</p>
     *
     * <ul>
     *   <li>本模型内设计的表：随同发布到目标 schema，返回 <code>schema.表</code>。</li>
     *   <li>治理 schema 已存在的物理表：按治理边界解析所属 owner，返回 <code>owner.表</code>。</li>
     * </ul>
     */
    private String resolveFkReference(String childTable, ModelField f, List<ModelTable> tables) {
        String target = f.getFkTargetTable().trim().toUpperCase();
        // 外键目标字段仅供展示/校验用，DDL 引用列名与目标字段名必须一致
        String targetCol = f.getFkTargetColumn() != null ? f.getFkTargetColumn().trim() : "";
        String owner = resolveFkOwner(target, tables);
        return owner + "." + target + "(" + targetCol + ")";
    }

    /**
     * 解析外键目标表所属 owner。
     *
     * <ul>
     *   <li>本模型内设计的表 → 部署 schema。</li>
     *   <li>治理 schema 已存在的物理表 → 按治理边界（LCQD/CPS%/DATAGOV）解析真实 owner。</li>
     *   <li>解析不到 → 回退部署 schema。</li>
     * </ul>
     */
    private String resolveFkOwner(String target, List<ModelTable> tables) {
        String schema = (targetSchema == null || targetSchema.trim().isEmpty())
                ? "LCQD" : targetSchema.trim().toUpperCase();
        for (ModelTable t : tables) {
            if (t.getTableName() != null && target.equalsIgnoreCase(t.getTableName())) {
                return schema;
            }
        }
        try {
            List<java.util.Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT OWNER FROM ALL_TABLES WHERE UPPER(TABLE_NAME) = ? AND (OWNER LIKE 'CPS%' OR OWNER IN ('LCQD','DATAGOV')) "
                            + "AND TABLE_NAME NOT LIKE 'DG\\_%' ESCAPE '\\' AND TABLE_NAME NOT LIKE 'RS\\_%' ESCAPE '\\' AND ROWNUM = 1",
                    target);
            if (!rows.isEmpty() && rows.get(0).get("OWNER") != null) {
                return String.valueOf(rows.get(0).get("OWNER")).toUpperCase();
            }
        } catch (Exception e) {
            log.warn("解析外键目标 owner 失败，table={}: {}", target, e.getMessage());
        }
        return schema;
    }

    // ====== 发布流程 ======

    /**
     * 发布模型：
     * 1. 分层规范校验（ERROR 级别的阻断发布）
     * 2. 流向合规校验
     * 3. 生成 DDL
     * 4. 创建版本快照
     * 5. 更新模型状态为 PUBLISHED
     *
     * @param modelId    模型ID
     * @param changeDesc 变更说明
     * @param createdBy  操作人
     * @return 发布结果
     */
    @Transactional
    public PublishResult publish(Long modelId, String changeDesc, String createdBy) {
        PublishResult result = new PublishResult();

        ModelDesign model = modelDesignDao.findById(modelId);
        if (model == null) {
            result.setSuccess(false);
            result.setMessage("模型不存在");
            return result;
        }

        // Step 1: 分层规范校验
        List<ValidationIssue> layerIssues = validateModel(modelId);
        boolean hasError = layerIssues.stream().anyMatch(i -> "ERROR".equals(i.getSeverity()));
        if (hasError) {
            result.setSuccess(false);
            result.setMessage("分层规范校验未通过，请修复后重试");
            result.setIssues(layerIssues);
            return result;
        }

        // Step 2: 流向校验
        List<ValidationIssue> flowIssues = validateFlow(modelId);
        boolean hasFlowError = flowIssues.stream().anyMatch(i -> "ERROR".equals(i.getSeverity()));
        if (hasFlowError) {
            result.setSuccess(false);
            result.setMessage("流向校验未通过（发现禁止流向），请检查源表分层");
            result.setIssues(flowIssues);
            return result;
        }
        result.setIssues(mergeIssues(layerIssues, flowIssues));

        // Step 3: 生成 DDL
        String ddl = generateDDL(modelId);
        result.setDdl(ddl);

        // Step 3.5: 真正落地物理表（发布的核心动作，DDL 会隐式提交）
        try {
            applyPhysicalDDL(modelId);
        } catch (Exception e) {
            log.error("发布失败：物理表落地失败, modelId={}", modelId, e);
            result.setSuccess(false);
            result.setMessage("发布失败：物理表创建失败 - " + e.getMessage());
            return result;
        }

        // Step 3.6: 同步建模标签到元数据工作台（DG_TABLE_BUSINESS_META）
        try {
            syncModeledTableMetaToWorkbench(modelId);
        } catch (Exception e) {
            log.warn("发布成功但同步建模标签到元数据工作台失败, modelId={}: {}", modelId, e.getMessage());
        }

        // Step 4: 创建版本快照
        int nextVersion = modelDesignDao.getMaxVersion(modelId) + 1;
        String snapshot = buildSnapshot(modelId);
        ModelVersion version = new ModelVersion();
        version.setModelId(modelId);
        version.setVersionNo(nextVersion);
        version.setDdlSql(ddl);
        version.setSnapshotJson(snapshot);
        version.setChangeDesc(changeDesc);
        version.setCreatedBy(createdBy);
        modelDesignDao.insertVersion(version);

        // Step 5: 更新状态
        modelDesignDao.updateStatus(modelId, "PUBLISHED");

        result.setSuccess(true);
        result.setVersionNo(nextVersion);
        result.setMessage("发布成功！版本 v" + nextVersion + " 已生成。");
        log.info("模型发布成功: {} v{} (ID={})", model.getModelName(), nextVersion, modelId);
        return result;
    }

    // ====== 版本管理 ======

    public List<ModelVersion> getVersions(Long modelId) {
        return modelDesignDao.findVersionsByModelId(modelId);
    }

    public ModelVersion getVersion(Long versionId) {
        return modelDesignDao.findVersionById(versionId);
    }

    public String getVersionDDL(Long versionId) {
        ModelVersion v = modelDesignDao.findVersionById(versionId);
        return v != null ? v.getDdlSql() : null;
    }

    // ====== 内部方法 ======

    /**
     * 构建模型快照 JSON
     */
    private String buildSnapshot(Long modelId) {
        JSONObject snap = new JSONObject();
        ModelDesign model = modelDesignDao.findById(modelId);
        if (model == null) return "{}";

        snap.put("modelName", model.getModelName());
        snap.put("layerCode", model.getLayerCode());
        snap.put("sourceTables", model.getSourceTables());

        JSONArray tablesArr = new JSONArray();
        List<ModelTable> tables = modelDesignDao.findTablesByModelId(modelId);
        for (ModelTable t : tables) {
            JSONObject tObj = new JSONObject();
            tObj.put("tableName", t.getTableName());
            tObj.put("tableAlias", t.getTableAlias());
            tObj.put("tableDesc", t.getTableDesc());
            tObj.put("partitionCol", t.getPartitionCol());
            tObj.put("tablespace", t.getTablespace());

            JSONArray fieldsArr = new JSONArray();
            List<ModelField> fields = modelDesignDao.findFieldsByTableId(t.getId());
            for (ModelField f : fields) {
                JSONObject fObj = new JSONObject();
                fObj.put("fieldName", f.getFieldName());
                fObj.put("fieldType", f.getFieldType());
                fObj.put("fieldLength", f.getFieldLength());
                fObj.put("fieldScale", f.getFieldScale());
                fObj.put("isNullable", f.getIsNullable());
                fObj.put("isPk", f.getIsPk());
                fObj.put("defaultValue", f.getDefaultValue());
                fObj.put("fieldComment", f.getFieldComment());
                fObj.put("fkTargetTable", f.getFkTargetTable());
                fObj.put("fkTargetColumn", f.getFkTargetColumn());
                fieldsArr.add(fObj);
            }
            tObj.put("fields", fieldsArr);
            tablesArr.add(tObj);
        }
        snap.put("tables", tablesArr);

        return snap.toJSONString();
    }

    private List<ValidationIssue> mergeIssues(List<ValidationIssue> a, List<ValidationIssue> b) {
        List<ValidationIssue> merged = new ArrayList<>(a);
        if (b != null) merged.addAll(b);
        return merged;
    }

    /**
     * 将模型下每张物理表的设计态元数据与标签同步到元数据工作台（DG_TABLE_BUSINESS_META）。
     *
     * <p>打通「数据建模（概念→逻辑→物理）配置的标签体系」到「元数据工作台画像」的数据链路：
     * 物理模型发布时，把表的中文名/描述、模型的分层/业务域，以及物理表挂载的标签
     * （BUSINESS/SECURITY/ASSET_CATEGORY）统一回写到表业务元数据，使元数据工作台能提取
     * 到真实标签，而不是空值或 mock 数据。</p>
     *
     * <p>映射关系：
     *   tableName(大写) → TABLE_NAME；tableAlias → TABLE_ALIAS；tableDesc → DESCRIPTION；
     *   model.layerCode → LAYER_TYPE；model.businessDomainId → DOMAIN_ID；
     *   model.businessDomainName → DOMAIN_PATH；
     *   DM_MODEL_TAG（BUSINESS/SECURITY/TECHNICAL 等设计态标签）→ BUSINESS_TAGS（逗号拼接）。</p>
     *
     * <p>说明：建模侧的 DM_BUSINESS_TAG 是扁平标签字典（BUSINESS/SECURITY/TECHNICAL），
     *   与工作台结构化维度（资产分类 LABEL_DICT_ASSET_CATEGORY、安全分类分级 LABEL_DICT_SECURITY）
     *   的编码体系并不相同，若强行把建模安全标签的 tagCode（如 TAG_SEC_HIGH）写入
     *   SECURITY_CATEGORY，工作台会展示原始编码而非友好中文。因此此处只把建模标签名统一
     *   回写到「业务标签」这一扁平维度；结构化维度由工作台各自的字典维护。</p>
     */
    private void syncModeledTableMetaToWorkbench(Long modelId) {
        ModelDesign model = modelDesignDao.findById(modelId);
        if (model == null) return;

        List<ModelTable> tables = modelDesignDao.findTablesByModelId(modelId);
        for (ModelTable table : tables) {
            if (table.getTableName() == null || table.getTableName().trim().isEmpty()) {
                continue;
            }
            List<ModelTableTag> tags = modelTableTagMapper.findByTableId(table.getId());

            java.util.Map<String, Object> params = new java.util.HashMap<>();
            params.put("tableName", table.getTableName().toUpperCase());
            params.put("tableAlias", table.getTableAlias());
            params.put("description", table.getTableDesc());
            params.put("domainId", model.getBusinessDomainId());
            params.put("domainPath", model.getBusinessDomainName());
            params.put("layerType", model.getLayerCode());
            params.put("ownerUser", model.getCreatedBy());

            // 将建模侧设计态标签（BUSINESS/SECURITY/TECHNICAL 等）统一拼接到业务标签维度。
            // 不再把 SECURITY 标签的 tagCode 强行写入 SECURITY_CATEGORY / SECURITY_LEVEL，
            // 避免工作台展示 TAG_SEC_HIGH 这类与结构化字典不匹配的原始编码。
            StringBuilder bizTags = new StringBuilder();
            if (tags != null) {
                for (ModelTableTag tag : tags) {
                    if (tag == null || tag.getTagName() == null || tag.getTagName().isEmpty()) {
                        continue;
                    }
                    if (bizTags.length() > 0) bizTags.append(",");
                    bizTags.append(tag.getTagName());
                }
            }
            params.put("businessTags", bizTags.length() > 0 ? bizTags.toString() : null);

            // 建模侧只维护 tableAlias/description/domainId/domainPath/layerType/ownerUser/业务标签；
            // 数据级别、量级、更新频率、敏感级别、资产分类、安全分类分级由元数据工作台维护。
            // 下游 update 为全量赋值（无 <if> 保护），此处必须先合并既有值，
            // 否则每发布一次模型，就会把这些列静默清成 NULL。
            TableBusinessMeta existingMeta = tableBusinessMetaService.getTableMetaDetail(
                    table.getTableName().toUpperCase());
            if (existingMeta != null) {
                params.putIfAbsent("ownerDept", existingMeta.getOwnerDept());
                params.putIfAbsent("dataLevel", existingMeta.getDataLevel());
                params.putIfAbsent("dataVolume", existingMeta.getDataVolume());
                params.putIfAbsent("updateFrequency", existingMeta.getUpdateFrequency());
                params.putIfAbsent("sensitiveLevel", existingMeta.getSensitiveLevel());
                params.putIfAbsent("assetCategoryCode", existingMeta.getAssetCategoryCode());
                params.putIfAbsent("assetCategoryName", existingMeta.getAssetCategoryName());
                params.putIfAbsent("securityCategory", existingMeta.getSecurityCategory());
                params.putIfAbsent("securityLevel", existingMeta.getSecurityLevel());
                // 建模侧没有业务标签时，保留工作台已维护的标签，避免发布后标签丢失
                if (params.get("businessTags") == null) {
                    params.put("businessTags", existingMeta.getBusinessTags());
                }
            }

            tableBusinessMetaService.saveTableMeta(params);
        }
    }

    // ====== DTO 类 ======

    public static class ValidationIssue {
        private String severity;  // ERROR/WARN/REVIEW
        private String message;
        private String ref;       // table:1 / field:2 / flow:ODS→ADS

        public ValidationIssue() {}
        public ValidationIssue(String severity, String message, String ref) {
            this.severity = severity;
            this.message = message;
            this.ref = ref;
        }

        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public String getRef() { return ref; }
        public void setRef(String ref) { this.ref = ref; }
    }

    public static class PublishResult {
        private boolean success;
        private String message;
        private Integer versionNo;
        private String ddl;
        private List<ValidationIssue> issues;

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public Integer getVersionNo() { return versionNo; }
        public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }

        public String getDdl() { return ddl; }
        public void setDdl(String ddl) { this.ddl = ddl; }

        public List<ValidationIssue> getIssues() { return issues; }
        public void setIssues(List<ValidationIssue> issues) { this.issues = issues; }
    }
}
