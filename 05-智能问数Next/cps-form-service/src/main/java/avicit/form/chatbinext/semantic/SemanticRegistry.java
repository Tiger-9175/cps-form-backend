package avicit.form.chatbinext.semantic;

import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component("chatBiNextSemanticRegistry")
public class SemanticRegistry {

    private static final Logger log = LoggerFactory.getLogger(SemanticRegistry.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SemanticModelStore modelStore;
    private final SemanticSchemaService schemaService;
    /** 已发布模型：只服务问数链路。 */
    private SemanticModel model;
    /** 草稿模型：管理端编辑，不直接影响问数。 */
    private SemanticModel draft;
    private Path storeFile;

    @Value("${chatbi-next.semantic-store:./data/semantic-model.json}")
    private String storePath;

    public SemanticRegistry(SemanticModelStore modelStore, SemanticSchemaService schemaService) {
        this.modelStore = modelStore;
        this.schemaService = schemaService;
    }

    @PostConstruct
    public void load() {
        storeFile = Paths.get(storePath).toAbsolutePath().normalize();
        // @PostConstruct 由容器直接回调，不经过 AOP 代理，这里显式切到 lcqd。
        DynamicDataSourceContextHolder.push("lcqd");
        try {
            // 已发布模型：规范化表 → 旧快照 → 文件/classpath 引导。
            model = modelStore.loadPublished();
            if (model == null) {
                model = modelStore.loadSnapshot();
            }
            if (model == null) {
                if (Files.exists(storeFile)) {
                    try (InputStream in = Files.newInputStream(storeFile)) {
                        model = objectMapper.readValue(in, SemanticModel.class);
                    }
                } else {
                    // 内网规范：不在 resources 下放业务数据文件；兜底文件由运行目录 data/ 提供。
                    log.warn("语义模型兜底文件不存在: {}，将以空模型启动（数据库可用时优先读库）", storeFile);
                    model = new SemanticModel();
                }
            }
            ensureRelationIds(model);
            try {
                modelStore.savePublished(model);
                if (modelStore.versions().isEmpty()) {
                    modelStore.publish(model, "SYSTEM", "初始版本");
                }
            } catch (Exception ignored) {
                // 数据库表尚未创建时继续使用文件兜底
            }

            // 草稿工作区：不存在时从已发布模型复制一份。
            draft = modelStore.loadDraft();
            if (draft == null) {
                draft = copyModel(model);
                ensureRelationIds(draft);
                try {
                    modelStore.saveDraft(draft);
                } catch (Exception ignored) {
                    // 保留内存草稿
                }
            }
            ensureRelationIds(draft);
        } catch (Exception e) {
            // 并入宿主后不允许子模块拖垮整个 cps-form，失败时降级为空模型。
            log.error("ChatBI Next 语义模型加载失败，问数功能将不可用（不影响宿主启动）", e);
            if (model == null) {
                model = new SemanticModel();
            }
            if (draft == null) {
                draft = new SemanticModel();
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private void ensureRelationIds(SemanticModel target) {
        if (target == null) {
            return;
        }
        int index = 1;
        for (SemanticRelation relation : target.getRelations()) {
            if (relation.getId() == null || relation.getId().trim().isEmpty()) {
                relation.setId("rel-" + index);
            }
            if (relation.getCardinality() == null || relation.getCardinality().trim().isEmpty()) {
                relation.setCardinality("MANY_TO_ONE");
            }
            index++;
        }
    }

    private SemanticModel copyModel(SemanticModel source) {
        try {
            return objectMapper.readValue(objectMapper.writeValueAsString(source), SemanticModel.class);
        } catch (Exception e) {
            throw new IllegalStateException("语义模型复制失败", e);
        }
    }

    /** 管理端新增/编辑：只改草稿，发布后才影响问数。 */
    public synchronized SemanticDataset upsertDataset(SemanticDataset dataset) {
        if (dataset == null || isBlank(dataset.getCode())) {
            throw new IllegalArgumentException("数据集编码不能为空");
        }
        SemanticDataset existing = draftDataset(dataset.getCode());
        if (existing != null) {
            existing.setName(dataset.getName());
            existing.setDomain(dataset.getDomain());
            existing.setSchema(dataset.getSchema());
            existing.setTable(dataset.getTable());
            existing.setDescription(dataset.getDescription());
            existing.setKeywords(dataset.getKeywords() == null
                    ? new ArrayList<>() : dataset.getKeywords());
            existing.setDefaultColumns(dataset.getDefaultColumns() == null
                    ? new ArrayList<>() : dataset.getDefaultColumns());
            existing.setColumns(dataset.getColumns() == null
                    ? new ArrayList<>() : dataset.getColumns());
        } else {
            draft.getDatasets().add(dataset);
        }
        persistDraft();
        return draftDataset(dataset.getCode());
    }

    /** 删除草稿数据集，并清理引用它的关系。 */
    public synchronized boolean deleteDataset(String code) {
        if (isBlank(code) || draftDataset(code) == null) {
            return false;
        }
        draft.getDatasets().removeIf(d -> d.getCode() != null
                && d.getCode().equalsIgnoreCase(code));
        draft.getRelations().removeIf(r ->
                (r.getLeftDataset() != null && r.getLeftDataset().equalsIgnoreCase(code))
                        || (r.getRightDataset() != null && r.getRightDataset().equalsIgnoreCase(code)));
        persistDraft();
        return true;
    }

    /** 新增关系；拒绝重复和不存在的数据集/字段。 */
    public synchronized SemanticRelation addRelation(SemanticRelation relation) {
        if (relation == null) {
            throw new IllegalArgumentException("关系不能为空");
        }
        SemanticDataset left = draftDataset(relation.getLeftDataset());
        SemanticDataset right = draftDataset(relation.getRightDataset());
        if (left == null || right == null) {
            throw new IllegalArgumentException("关系引用的数据集不存在");
        }
        if (left.column(relation.getLeftColumn()) == null
                || right.column(relation.getRightColumn()) == null) {
            throw new IllegalArgumentException("关系引用的字段不存在");
        }
        if (left.getCode().equalsIgnoreCase(right.getCode())
                && relation.getLeftColumn().equalsIgnoreCase(relation.getRightColumn())) {
            throw new IllegalArgumentException("关系两侧不能是同一个字段");
        }
        validateRelation(relation);
        if (findRelation(relation.getLeftDataset(), relation.getLeftColumn(),
                relation.getRightDataset(), relation.getRightColumn()) != null) {
            throw new IllegalArgumentException("关系已存在");
        }
        if (createsCycle(relation.getLeftDataset(), relation.getRightDataset(), null)) {
            throw new IllegalArgumentException("关系会形成循环依赖，已拒绝");
        }
        if (relation.getId() == null || relation.getId().trim().isEmpty()) {
            relation.setId("rel-" + System.currentTimeMillis());
        }
        draft.getRelations().add(relation);
        persistDraft();
        return relation;
    }

    /** 编辑关系：从图中替换旧边后重新校验重复和环。 */
    public synchronized SemanticRelation updateRelation(String id, SemanticRelation replacement) {
        if (isBlank(id) || replacement == null) {
            throw new IllegalArgumentException("关系不存在");
        }
        SemanticRelation old = null;
        for (SemanticRelation relation : draftRelations()) {
            if (id.equals(relation.getId())) {
                old = relation;
                break;
            }
        }
        if (old == null) {
            throw new IllegalArgumentException("关系不存在: " + id);
        }
        SemanticDataset left = draftDataset(replacement.getLeftDataset());
        SemanticDataset right = draftDataset(replacement.getRightDataset());
        if (left == null || right == null) {
            throw new IllegalArgumentException("关系引用的数据集不存在");
        }
        if (left.column(replacement.getLeftColumn()) == null
                || right.column(replacement.getRightColumn()) == null) {
            throw new IllegalArgumentException("关系引用的字段不存在");
        }
        if (left.getCode().equalsIgnoreCase(right.getCode())
                && replacement.getLeftColumn().equalsIgnoreCase(replacement.getRightColumn())) {
            throw new IllegalArgumentException("关系两侧不能是同一个字段");
        }
        if (replacement.getJoinType() == null || replacement.getJoinType().trim().isEmpty()) {
            replacement.setJoinType("LEFT JOIN");
        }
        boolean cardinalityChanged = old.getCardinality() == null
                || !old.getCardinality().equalsIgnoreCase(replacement.getCardinality());
        validateRelation(replacement, cardinalityChanged);
        for (SemanticRelation relation : draftRelations()) {
            if (!id.equals(relation.getId())
                    && same(relation.getLeftDataset(), replacement.getLeftDataset())
                    && same(relation.getLeftColumn(), replacement.getLeftColumn())
                    && same(relation.getRightDataset(), replacement.getRightDataset())
                    && same(relation.getRightColumn(), replacement.getRightColumn())) {
                throw new IllegalArgumentException("关系已存在");
            }
        }
        if (createsCycle(replacement.getLeftDataset(), replacement.getRightDataset(), id)) {
            throw new IllegalArgumentException("关系会形成循环依赖，已拒绝");
        }
        replacement.setId(id);
        int position = draft.getRelations().indexOf(old);
        draft.getRelations().set(position, replacement);
        persistDraft();
        return replacement;
    }

    private void validateRelation(SemanticRelation relation) {
        validateRelation(relation, true);
    }

    private void validateRelation(SemanticRelation relation, boolean checkCardinality) {
        if (relation.getJoinType() == null || relation.getJoinType().trim().isEmpty()) {
            relation.setJoinType("LEFT JOIN");
        }
        if (!"LEFT JOIN".equalsIgnoreCase(relation.getJoinType())
                && !"JOIN".equalsIgnoreCase(relation.getJoinType())
                && !"INNER JOIN".equalsIgnoreCase(relation.getJoinType())) {
            throw new IllegalArgumentException("仅支持 LEFT JOIN / JOIN / INNER JOIN");
        }
        if (relation.getCardinality() == null || relation.getCardinality().trim().isEmpty()) {
            relation.setCardinality("MANY_TO_ONE");
        }
        java.util.Set<String> cardinalities = new java.util.HashSet<>();
        cardinalities.add("ONE_TO_ONE");
        cardinalities.add("ONE_TO_MANY");
        cardinalities.add("MANY_TO_ONE");
        cardinalities.add("MANY_TO_MANY");
        if (!cardinalities.contains(relation.getCardinality().toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException("不支持的关系基数: " + relation.getCardinality());
        }
        SemanticDataset left = draftDataset(relation.getLeftDataset());
        SemanticDataset right = draftDataset(relation.getRightDataset());
        SemanticColumn leftColumn = left == null ? null : left.column(relation.getLeftColumn());
        SemanticColumn rightColumn = right == null ? null : right.column(relation.getRightColumn());
        String leftFamily = typeFamily(leftColumn == null ? null : leftColumn.getType());
        String rightFamily = typeFamily(rightColumn == null ? null : rightColumn.getType());
        if (!"UNKNOWN".equals(leftFamily) && !"UNKNOWN".equals(rightFamily)
                && !leftFamily.equals(rightFamily)) {
            throw new IllegalArgumentException("关系字段类型不兼容: "
                    + leftColumn.getType() + " vs " + rightColumn.getType());
        }
        if (checkCardinality && schemaService != null && left != null && right != null) {
            String actual = schemaService.actualCardinality(left.getSchema(), left.getTable(),
                    relation.getLeftColumn(), right.getTable(), relation.getRightColumn());
            String declared = relation.getCardinality().toUpperCase(Locale.ROOT);
            if (!"UNKNOWN".equals(actual) && !supports(declared, actual)) {
                throw new IllegalArgumentException("关系基数与数据分布不符：声明 "
                        + declared + "，实际 " + actual);
            }
        }
    }

    private boolean supports(String declared, String actual) {
        if ("ONE_TO_ONE".equals(actual)) {
            return true;
        }
        if ("ONE_TO_MANY".equals(actual)) {
            return "ONE_TO_MANY".equals(declared) || "MANY_TO_MANY".equals(declared);
        }
        if ("MANY_TO_ONE".equals(actual)) {
            return "MANY_TO_ONE".equals(declared) || "MANY_TO_MANY".equals(declared);
        }
        return "MANY_TO_MANY".equals(declared);
    }

    private String typeFamily(String type) {
        String value = type == null ? "" : type.toUpperCase(Locale.ROOT);
        if (value.contains("NUMBER") || value.contains("DECIMAL")
                || value.contains("FLOAT") || value.contains("INT")) {
            return "NUMBER";
        }
        if (value.contains("DATE") || value.contains("TIMESTAMP")) {
            return "DATE";
        }
        if (value.contains("CHAR") || value.contains("CLOB")
                || value.contains("TEXT") || value.contains("STRING")) {
            return "STRING";
        }
        return "UNKNOWN";
    }

    /** 有向图环检测：left→right 之间已存在反向路径则拒绝。 */
    private boolean createsCycle(String left, String right, String excludeRelationId) {
        if (left == null || right == null) {
            return true;
        }
        if (left.equalsIgnoreCase(right)) {
            return true;
        }
        java.util.Set<String> visited = new java.util.HashSet<>();
        java.util.Deque<String> queue = new java.util.ArrayDeque<>();
        queue.add(right);
        while (!queue.isEmpty()) {
            String node = queue.removeFirst();
            if (!visited.add(node.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (node.equalsIgnoreCase(left)) {
                return true;
            }
            for (SemanticRelation relation : draftRelations()) {
                if (excludeRelationId != null && excludeRelationId.equals(relation.getId())) {
                    continue;
                }
                if (relation.getLeftDataset() != null
                        && relation.getLeftDataset().equalsIgnoreCase(node)
                        && relation.getRightDataset() != null
                        && !visited.contains(relation.getRightDataset().toLowerCase(Locale.ROOT))) {
                    queue.add(relation.getRightDataset());
                }
            }
        }
        return false;
    }

    public synchronized boolean deleteRelation(String id) {
        boolean removed = draft.getRelations().removeIf(r -> id != null && id.equals(r.getId()));
        if (removed) {
            persistDraft();
        }
        return removed;
    }

    public synchronized boolean deleteRelation(String leftDataset, String leftColumn,
                                               String rightDataset, String rightColumn) {
        boolean removed = draft.getRelations().removeIf(r ->
                same(r.getLeftDataset(), leftDataset)
                        && same(r.getLeftColumn(), leftColumn)
                        && same(r.getRightDataset(), rightDataset)
                        && same(r.getRightColumn(), rightColumn));
        if (removed) {
            persistDraft();
        }
        return removed;
    }

    public SemanticRelation findRelation(String leftDataset, String leftColumn,
                                         String rightDataset, String rightColumn) {
        for (SemanticRelation relation : draftRelations()) {
            if (same(relation.getLeftDataset(), leftDataset)
                    && same(relation.getLeftColumn(), leftColumn)
                    && same(relation.getRightDataset(), rightDataset)
                    && same(relation.getRightColumn(), rightColumn)) {
                return relation;
            }
        }
        return null;
    }

    private static boolean same(String a, String b) {
        return a != null && b != null && a.equalsIgnoreCase(b);
    }

    /** 提交草稿审批，不改变已发布模型。 */
    public synchronized Map<String, Object> submit(String user, String note) {
        try {
            return modelStore.submit(draft, user, note);
        } catch (Exception e) {
            throw new IllegalStateException("版本提交失败: " + e.getMessage(), e);
        }
    }

    public synchronized void approve(String versionId, String user) {
        modelStore.approve(versionId, user);
    }

    public synchronized SemanticModel publishVersion(String versionId, String user) {
        model = modelStore.publishVersion(versionId, user);
        draft = copyModel(model);
        ensureRelationIds(model);
        ensureRelationIds(draft);
        try {
            modelStore.saveDraft(draft);
        } catch (Exception ignored) {
            // 已发布模型已生效，草稿同步失败不阻断发布结果
        }
        return model;
    }

    /** 兼容旧的一步发布。 */
    public synchronized Map<String, Object> publish(String user, String note) {
        Map<String, Object> submitted = submit(user, note);
        approve(String.valueOf(submitted.get("id")), user);
        publishVersion(String.valueOf(submitted.get("id")), user);
        submitted.put("status", "PUBLISHED");
        return submitted;
    }

    public List<Map<String, Object>> versions() {
        try {
            return modelStore.versions();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public SemanticModel versionModel(String versionId) {
        return modelStore.versionModel(versionId);
    }

    public synchronized SemanticModel rollback(String versionId, String user) {
        try {
            model = modelStore.rollback(versionId, user);
            draft = copyModel(model);
            ensureRelationIds(model);
            ensureRelationIds(draft);
            return model;
        } catch (Exception e) {
            throw new IllegalStateException("语义模型回滚失败: " + e.getMessage(), e);
        }
    }

    private void persistDraft() {
        Exception dbError = null;
        try {
            modelStore.saveDraft(draft);
        } catch (Exception e) {
            dbError = e;
        }
        try {
            if (storeFile.getParent() != null) {
                Files.createDirectories(storeFile.getParent());
            }
            try (OutputStream out = Files.newOutputStream(storeFile)) {
                objectMapper.writerWithDefaultPrettyPrinter().writeValue(out, draft);
            }
        } catch (Exception fileError) {
            if (dbError != null) {
                throw new IllegalStateException("草稿保存失败: "
                        + dbError.getMessage() + "；文件兜底失败: " + fileError.getMessage(), fileError);
            }
            throw new IllegalStateException("草稿文件兜底保存失败: " + fileError.getMessage(), fileError);
        }
        if (dbError != null) {
            throw new IllegalStateException("草稿数据库保存失败: " + dbError.getMessage(), dbError);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public SemanticModel model() {
        return model;
    }

    public SemanticModel draftModel() {
        return draft;
    }

    public List<SemanticDataset> datasets() {
        return model == null ? Collections.emptyList() : model.getDatasets();
    }

    public SemanticDataset dataset(String code) {
        return model == null ? null : model.dataset(code);
    }

    public List<SemanticDataset> draftDatasets() {
        return draft == null ? Collections.emptyList() : draft.getDatasets();
    }

    public SemanticDataset draftDataset(String code) {
        return draft == null ? null : draft.dataset(code);
    }

    public List<SemanticRelation> relations() {
        return model == null ? Collections.emptyList() : model.getRelations();
    }

    public List<SemanticRelation> draftRelations() {
        return draft == null ? Collections.emptyList() : draft.getRelations();
    }

    public Set<String> allowedTables() {
        Set<String> tables = new LinkedHashSet<>();
        for (SemanticDataset dataset : datasets()) {
            if (dataset.getTable() != null) {
                tables.add(dataset.getTable().toUpperCase(Locale.ROOT));
            }
        }
        return tables;
    }

    public SemanticRelation relation(String left, String right) {
        for (SemanticRelation relation : relations()) {
            if (relation.getLeftDataset() != null
                    && relation.getLeftDataset().equalsIgnoreCase(left)
                    && relation.getRightDataset() != null
                    && relation.getRightDataset().equalsIgnoreCase(right)) {
                return relation;
            }
        }
        return null;
    }

    public List<SemanticDataset> search(String question) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);
        List<SemanticDataset> result = new ArrayList<>();
        for (SemanticDataset dataset : datasets()) {
            int score = 0;
            if (dataset.getName() != null && q.contains(dataset.getName().toLowerCase(Locale.ROOT))) {
                score += 10;
            }
            for (String keyword : dataset.getKeywords()) {
                if (keyword != null && q.contains(keyword.toLowerCase(Locale.ROOT))) {
                    score += 6;
                }
            }
            for (SemanticColumn column : dataset.getColumns()) {
                if (column.getBusinessName() != null
                        && q.contains(column.getBusinessName().toLowerCase(Locale.ROOT))) {
                    score += 2;
                }
                for (String alias : column.getAliases()) {
                    if (alias != null && q.contains(alias.toLowerCase(Locale.ROOT))) {
                        score += 1;
                    }
                }
            }
            if (score > 0) {
                result.add(dataset);
            }
        }
        result.sort((a, b) -> Integer.compare(score(b, q), score(a, q)));
        return result;
    }

    private int score(SemanticDataset dataset, String q) {
        int score = 0;
        if (dataset.getName() != null && q.contains(dataset.getName().toLowerCase(Locale.ROOT))) {
            score += 10;
        }
        for (String keyword : dataset.getKeywords()) {
            if (keyword != null && q.contains(keyword.toLowerCase(Locale.ROOT))) {
                score += 6;
            }
        }
        return score;
    }
}
