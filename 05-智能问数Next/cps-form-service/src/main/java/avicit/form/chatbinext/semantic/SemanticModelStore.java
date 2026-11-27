package avicit.form.chatbinext.semantic;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 语义模型规范化存储：DRAFT / PUBLISHED 工作区 + 版本审批快照。 */
@Service("chatBiNextSemanticModelStore")
@DS("lcqd")
public class SemanticModelStore {

    private static final String MODEL_ID = "default";
    private static final String DEFAULT_VERSION = "pilot-2026-11";
    private static final String DRAFT = "DRAFT";
    private static final String PUBLISHED = "PUBLISHED";

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public SemanticModelStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public SemanticModel loadPublished() {
        return load(PUBLISHED);
    }

    public SemanticModel loadDraft() {
        return load(DRAFT);
    }

    /** 兼容旧调用：返回已发布模型。 */
    public SemanticModel load() {
        return loadPublished();
    }

    private SemanticModel load(String workspace) {
        try {
            List<Map<String, Object>> datasetRows = jdbcTemplate.queryForList(
                    "SELECT ID, CODE, NAME, DOMAIN, SCHEMA_NAME, TABLE_NAME, DESCRIPTION, "
                            + "KEYWORDS_JSON, DEFAULT_COLUMNS_JSON FROM LCQD.CHATBI_NEXT_SEM_DATASET "
                            + "WHERE WORKSPACE = ? ORDER BY SORT_NO, CODE", workspace);
            if (datasetRows.isEmpty()) {
                return null;
            }
            SemanticModel model = new SemanticModel();
            model.setVersion(modelVersion());
            for (Map<String, Object> row : datasetRows) {
                String datasetId = String.valueOf(row.get("ID"));
                SemanticDataset dataset = new SemanticDataset();
                dataset.setCode(str(row.get("CODE")));
                dataset.setName(str(row.get("NAME")));
                dataset.setDomain(str(row.get("DOMAIN")));
                dataset.setSchema(str(row.get("SCHEMA_NAME")));
                dataset.setTable(str(row.get("TABLE_NAME")));
                dataset.setDescription(str(row.get("DESCRIPTION")));
                dataset.setKeywords(readList(str(row.get("KEYWORDS_JSON"))));
                dataset.setDefaultColumns(readList(str(row.get("DEFAULT_COLUMNS_JSON"))));
                List<Map<String, Object>> columnRows = jdbcTemplate.queryForList(
                        "SELECT COLUMN_NAME, BUSINESS_NAME, DATA_TYPE, ROLE, DESCRIPTION, ALIASES_JSON "
                                + "FROM LCQD.CHATBI_NEXT_SEM_COLUMN WHERE DATASET_ID = ? AND WORKSPACE = ? ORDER BY SORT_NO",
                        datasetId, workspace);
                List<SemanticColumn> columns = new ArrayList<>();
                for (Map<String, Object> col : columnRows) {
                    SemanticColumn column = new SemanticColumn();
                    column.setName(str(col.get("COLUMN_NAME")));
                    column.setBusinessName(str(col.get("BUSINESS_NAME")));
                    column.setType(str(col.get("DATA_TYPE")));
                    column.setRole(str(col.get("ROLE")));
                    column.setDescription(str(col.get("DESCRIPTION")));
                    column.setAliases(readList(str(col.get("ALIASES_JSON"))));
                    columns.add(column);
                }
                dataset.setColumns(columns);
                model.getDatasets().add(dataset);
            }
            List<Map<String, Object>> relationRows = jdbcTemplate.queryForList(
                    "SELECT ID, LEFT_DATASET, LEFT_COLUMN, RIGHT_DATASET, RIGHT_COLUMN, "
                            + "JOIN_TYPE, CARDINALITY FROM LCQD.CHATBI_NEXT_SEM_RELATION "
                            + "WHERE WORKSPACE = ? ORDER BY ID", workspace);
            for (Map<String, Object> row : relationRows) {
                SemanticRelation relation = new SemanticRelation();
                relation.setId(str(row.get("ID")));
                relation.setLeftDataset(str(row.get("LEFT_DATASET")));
                relation.setLeftColumn(str(row.get("LEFT_COLUMN")));
                relation.setRightDataset(str(row.get("RIGHT_DATASET")));
                relation.setRightColumn(str(row.get("RIGHT_COLUMN")));
                relation.setJoinType(str(row.get("JOIN_TYPE")));
                relation.setCardinality(str(row.get("CARDINALITY")));
                model.getRelations().add(relation);
            }
            return model;
        } catch (Exception e) {
            return null;
        }
    }

    /** 兼容旧单文档表。 */
    public SemanticModel loadSnapshot() {
        try {
            List<String> rows = jdbcTemplate.query(
                    "SELECT MODEL_JSON FROM LCQD.CHATBI_NEXT_SEMANTIC_MODEL WHERE ID = ?",
                    (rs, rowNum) -> rs.getString(1), MODEL_ID);
            if (rows.isEmpty() || rows.get(0) == null || rows.get(0).trim().isEmpty()) {
                return null;
            }
            return objectMapper.readValue(rows.get(0), SemanticModel.class);
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional
    public void saveDraft(SemanticModel model) {
        save(model, DRAFT);
    }

    @Transactional
    public void savePublished(SemanticModel model) {
        save(model, PUBLISHED);
    }

    /** 兼容旧调用。 */
    @Transactional
    public void save(SemanticModel model) {
        savePublished(model);
    }

    @Transactional
    public void save(SemanticModel model, String workspace) {
        try {
            boolean draft = DRAFT.equals(workspace);
            jdbcTemplate.update("DELETE FROM LCQD.CHATBI_NEXT_SEM_COLUMN WHERE WORKSPACE = ?", workspace);
            jdbcTemplate.update("DELETE FROM LCQD.CHATBI_NEXT_SEM_RELATION WHERE WORKSPACE = ?", workspace);
            jdbcTemplate.update("DELETE FROM LCQD.CHATBI_NEXT_SEM_DATASET WHERE WORKSPACE = ?", workspace);

            int datasetSort = 0;
            for (SemanticDataset dataset : model.getDatasets()) {
                String datasetId = (draft ? "draft-ds-" : "ds-") + dataset.getCode();
                jdbcTemplate.update(
                        "INSERT INTO LCQD.CHATBI_NEXT_SEM_DATASET "
                                + "(ID, CODE, NAME, DOMAIN, SCHEMA_NAME, TABLE_NAME, DESCRIPTION, "
                                + "KEYWORDS_JSON, DEFAULT_COLUMNS_JSON, SORT_NO, WORKSPACE, UPDATED_AT, UPDATED_BY) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, 'SYSTEM')",
                        datasetId, dataset.getCode(), dataset.getName(), dataset.getDomain(),
                        dataset.getSchema(), dataset.getTable(), dataset.getDescription(),
                        writeJson(dataset.getKeywords()), writeJson(dataset.getDefaultColumns()),
                        datasetSort++, workspace);
                int columnSort = 0;
                for (SemanticColumn column : dataset.getColumns()) {
                    jdbcTemplate.update(
                            "INSERT INTO LCQD.CHATBI_NEXT_SEM_COLUMN "
                                    + "(ID, DATASET_ID, COLUMN_NAME, BUSINESS_NAME, DATA_TYPE, ROLE, "
                                    + "DESCRIPTION, ALIASES_JSON, SORT_NO, WORKSPACE) "
                                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                            "col-" + UUID.randomUUID().toString().replace("-", ""),
                            datasetId, column.getName(), column.getBusinessName(), column.getType(),
                            column.getRole(), column.getDescription(), writeJson(column.getAliases()),
                            columnSort++, workspace);
                }
            }
            for (SemanticRelation relation : model.getRelations()) {
                String relationId = relation.getId();
                if (relationId == null || relationId.trim().isEmpty()) {
                    relationId = "rel-" + UUID.randomUUID().toString().replace("-", "");
                    relation.setId(relationId);
                }
                // 草稿和已发布使用独立主键，避免互相覆盖
                String storedId;
                if (draft) {
                    storedId = relationId.startsWith("draft-") ? relationId : "draft-" + relationId;
                } else {
                    storedId = relationId.startsWith("draft-")
                            ? relationId.substring("draft-".length()) : relationId;
                }
                jdbcTemplate.update(
                        "INSERT INTO LCQD.CHATBI_NEXT_SEM_RELATION "
                                + "(ID, LEFT_DATASET, LEFT_COLUMN, RIGHT_DATASET, RIGHT_COLUMN, "
                                + "JOIN_TYPE, CARDINALITY, WORKSPACE, UPDATED_AT, UPDATED_BY) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, 'SYSTEM')",
                        storedId, relation.getLeftDataset(), relation.getLeftColumn(),
                        relation.getRightDataset(), relation.getRightColumn(),
                        relation.getJoinType(), relation.getCardinality() == null
                                ? "MANY_TO_ONE" : relation.getCardinality(), workspace);
            }
            if (!draft) {
                String json = objectMapper.writeValueAsString(model);
                int updated = jdbcTemplate.update(
                        "UPDATE LCQD.CHATBI_NEXT_SEMANTIC_MODEL "
                                + "SET MODEL_JSON = ?, MODEL_VERSION = ?, UPDATED_AT = SYSDATE, UPDATED_BY = 'SYSTEM' "
                                + "WHERE ID = ?",
                        json, model.getVersion(), MODEL_ID);
                if (updated == 0) {
                    jdbcTemplate.update(
                            "INSERT INTO LCQD.CHATBI_NEXT_SEMANTIC_MODEL "
                                    + "(ID, MODEL_VERSION, MODEL_JSON, UPDATED_AT, UPDATED_BY) "
                                    + "VALUES (?, ?, ?, SYSDATE, 'SYSTEM')",
                            MODEL_ID, model.getVersion(), json);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("语义模型规范化保存失败: " + e.getMessage(), e);
        }
    }

    /** 提交草稿审批，生成 PENDING 快照；不改变已发布模型。 */
    @Transactional
    public Map<String, Object> submit(SemanticModel draft, String user, String note) {
        try {
            Integer next = jdbcTemplate.queryForObject(
                    "SELECT LCQD.SEQ_NEXT_SEM_VERSION.NEXTVAL FROM DUAL", Integer.class);
            String id = "ver-" + UUID.randomUUID().toString().replace("-", "");
            jdbcTemplate.update(
                    "INSERT INTO LCQD.CHATBI_NEXT_SEM_VERSION "
                            + "(ID, VERSION_NO, MODEL_JSON, STATUS, NOTE, CREATED_BY, CREATED_AT) "
                            + "VALUES (?, ?, ?, 'PENDING', ?, ?, SYSDATE)",
                    id, next, writeJson(draft), note, user);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", id);
            result.put("versionNo", next);
            result.put("status", "PENDING");
            return result;
        } catch (Exception e) {
            throw new IllegalStateException("版本提交失败: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void approve(String versionId, String user) {
        int updated = jdbcTemplate.update(
                "UPDATE LCQD.CHATBI_NEXT_SEM_VERSION SET STATUS = 'APPROVED', "
                        + "APPROVED_BY = ?, APPROVED_AT = SYSDATE WHERE ID = ? AND STATUS = 'PENDING'",
                user, versionId);
        if (updated == 0) {
            throw new IllegalArgumentException("版本不存在或不是待审批状态: " + versionId);
        }
    }

    /** 发布已审批版本；版本快照必须处于 APPROVED。 */
    @Transactional
    public SemanticModel publishVersion(String versionId, String user) {
        try {
            List<String> rows = jdbcTemplate.query(
                    "SELECT MODEL_JSON FROM LCQD.CHATBI_NEXT_SEM_VERSION WHERE ID = ? AND STATUS = 'APPROVED'",
                    (rs, rowNum) -> rs.getString(1), versionId);
            if (rows.isEmpty()) {
                throw new IllegalArgumentException("版本不存在或未审批: " + versionId);
            }
            SemanticModel model = objectMapper.readValue(rows.get(0), SemanticModel.class);
            savePublished(model);
            jdbcTemplate.update("UPDATE LCQD.CHATBI_NEXT_SEM_VERSION SET STATUS = 'ARCHIVED' "
                    + "WHERE STATUS = 'PUBLISHED'");
            jdbcTemplate.update("UPDATE LCQD.CHATBI_NEXT_SEM_VERSION "
                            + "SET STATUS = 'PUBLISHED', PUBLISHED_BY = ?, PUBLISHED_AT = SYSDATE WHERE ID = ?",
                    user, versionId);
            return model;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("版本发布失败: " + e.getMessage(), e);
        }
    }

    /** 保留旧的一步发布：提交 + 审批 + 发布，供兼容调用。 */
    @Transactional
    public Map<String, Object> publish(SemanticModel model, String user, String note) {
        Map<String, Object> submitted = submit(model, user, note);
        approve(String.valueOf(submitted.get("id")), user);
        publishVersion(String.valueOf(submitted.get("id")), user);
        submitted.put("status", "PUBLISHED");
        return submitted;
    }

    public List<Map<String, Object>> versions() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT ID, VERSION_NO, STATUS, NOTE, CREATED_BY, "
                        + "TO_CHAR(CREATED_AT, 'YYYY-MM-DD HH24:MI:SS') AS CREATED_AT, "
                        + "APPROVED_BY, TO_CHAR(APPROVED_AT, 'YYYY-MM-DD HH24:MI:SS') AS APPROVED_AT, "
                        + "TO_CHAR(PUBLISHED_AT, 'YYYY-MM-DD HH24:MI:SS') AS PUBLISHED_AT "
                        + "FROM LCQD.CHATBI_NEXT_SEM_VERSION ORDER BY VERSION_NO DESC");
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("ID"));
            item.put("versionNo", row.get("VERSION_NO"));
            item.put("status", row.get("STATUS"));
            item.put("note", row.get("NOTE"));
            item.put("createdBy", row.get("CREATED_BY"));
            item.put("createdAt", row.get("CREATED_AT"));
            item.put("approvedBy", row.get("APPROVED_BY"));
            item.put("approvedAt", row.get("APPROVED_AT"));
            item.put("publishedAt", row.get("PUBLISHED_AT"));
            out.add(item);
        }
        return out;
    }

    public SemanticModel versionModel(String versionId) {
        List<String> rows = jdbcTemplate.query(
                "SELECT MODEL_JSON FROM LCQD.CHATBI_NEXT_SEM_VERSION WHERE ID = ?",
                (rs, rowNum) -> rs.getString(1), versionId);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("版本不存在: " + versionId);
        }
        try {
            return objectMapper.readValue(rows.get(0), SemanticModel.class);
        } catch (Exception e) {
            throw new IllegalStateException("版本解析失败: " + e.getMessage(), e);
        }
    }

    @Transactional
    public SemanticModel rollback(String versionId, String user) {
        try {
            SemanticModel model = versionModel(versionId);
            saveDraft(model);
            savePublished(model);
            Integer next = jdbcTemplate.queryForObject(
                    "SELECT LCQD.SEQ_NEXT_SEM_VERSION.NEXTVAL FROM DUAL", Integer.class);
            String id = "ver-" + UUID.randomUUID().toString().replace("-", "");
            jdbcTemplate.update("UPDATE LCQD.CHATBI_NEXT_SEM_VERSION SET STATUS = 'ARCHIVED' "
                    + "WHERE STATUS = 'PUBLISHED'");
            jdbcTemplate.update(
                    "INSERT INTO LCQD.CHATBI_NEXT_SEM_VERSION "
                            + "(ID, VERSION_NO, MODEL_JSON, STATUS, NOTE, CREATED_BY, CREATED_AT, "
                            + "APPROVED_BY, APPROVED_AT, PUBLISHED_BY, PUBLISHED_AT) "
                            + "VALUES (?, ?, ?, 'PUBLISHED', ?, ?, SYSDATE, ?, SYSDATE, ?, SYSDATE)",
                    id, next, writeJson(model), "回滚到 " + versionId, user, user, user);
            return model;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("版本回滚失败: " + e.getMessage(), e);
        }
    }

    private String modelVersion() {
        try {
            List<String> rows = jdbcTemplate.query(
                    "SELECT MODEL_VERSION FROM LCQD.CHATBI_NEXT_SEMANTIC_MODEL WHERE ID = ?",
                    (rs, rowNum) -> rs.getString(1), MODEL_ID);
            return rows.isEmpty() || rows.get(0) == null ? DEFAULT_VERSION : rows.get(0);
        } catch (Exception e) {
            return DEFAULT_VERSION;
        }
    }

    private String writeJson(Object value) throws Exception {
        return objectMapper.writeValueAsString(value == null ? new ArrayList<>() : value);
    }

    private List<String> readList(String json) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new ArrayList<>();
            }
            return objectMapper.readValue(json, new TypeReference<List<String>>() { });
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
