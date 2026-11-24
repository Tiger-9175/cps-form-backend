package avicit.form.chatbi.next.rest;

import avicit.form.chatbi.next.dto.AskRequest;
import avicit.form.chatbi.next.dto.AskResponse;
import avicit.form.chatbi.next.dto.GuardResult;
import avicit.form.chatbi.next.dto.RepairResult;
import avicit.form.chatbi.next.config.ChatBiNextAuditService;
import avicit.form.chatbi.next.config.ChatBiNextUserContext;
import avicit.form.chatbi.next.semantic.SemanticDataset;
import avicit.form.chatbi.next.semantic.SemanticDiffService;
import avicit.form.chatbi.next.semantic.SemanticRegistry;
import avicit.form.chatbi.next.semantic.SemanticRelation;
import avicit.form.chatbi.next.semantic.SemanticSchemaService;
import avicit.form.chatbi.next.service.AskService;
import avicit.form.chatbi.next.service.BenchmarkCompareService;
import avicit.form.chatbi.next.sql.SqlGuard;
import avicit.form.chatbi.next.sql.SqlRepairService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin
@RestController
@RequestMapping("/api/chatbi-next")
public class ChatBiNextController {

    private final AskService askService;
    private final SemanticRegistry registry;
    private final SqlGuard guard;
    private final SqlRepairService repairService;
    private final BenchmarkCompareService compareService;
    private final SemanticSchemaService schemaService;
    private final SemanticDiffService diffService;
    private final ChatBiNextAuditService auditService;

    public ChatBiNextController(AskService askService,
                                SemanticRegistry registry,
                                SqlGuard guard,
                                SqlRepairService repairService,
                                BenchmarkCompareService compareService,
                                SemanticSchemaService schemaService,
                                SemanticDiffService diffService,
                                ChatBiNextAuditService auditService) {
        this.askService = askService;
        this.registry = registry;
        this.guard = guard;
        this.repairService = repairService;
        this.compareService = compareService;
        this.schemaService = schemaService;
        this.diffService = diffService;
        this.auditService = auditService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", "chatbi-next");
        data.put("semanticVersion", registry.model().getVersion());
        data.put("datasets", registry.datasets().size());
        return data;
    }

    @PostMapping("/ask")
    public AskResponse ask(@RequestBody AskRequest request) {
        return askService.ask(request == null ? null : request.getQuestion(),
                request == null ? null : request.getEngine(),
                request == null ? null : request.getSessionId());
    }

    @GetMapping("/semantic/datasets")
    public List<SemanticDataset> datasets() {
        return registry.draftDatasets();
    }

    @GetMapping("/semantic/datasets/{code}")
    public SemanticDataset dataset(@PathVariable String code) {
        SemanticDataset dataset = registry.draftDataset(code);
        if (dataset == null) {
            throw new IllegalArgumentException("数据集不存在: " + code);
        }
        return dataset;
    }

    @GetMapping("/semantic/relations")
    public List<SemanticRelation> relations() {
        return registry.draftRelations();
    }

    @PostMapping("/semantic/relations")
    public SemanticRelation createRelation(@RequestBody SemanticRelation relation) {
        SemanticRelation saved = registry.addRelation(relation);
        auditService.recordFieldChanges(ChatBiNextUserContext.get(), "RELATION_CREATE",
                "RELATION", saved.getId(), null, relationMap(saved));
        return saved;
    }

    @PutMapping("/semantic/relations/{id}")
    public SemanticRelation updateRelation(@PathVariable String id,
                                           @RequestBody SemanticRelation relation) {
        SemanticRelation before = findDraftRelation(id);
        SemanticRelation saved = registry.updateRelation(id, relation);
        auditService.recordFieldChanges(ChatBiNextUserContext.get(), "RELATION_UPDATE",
                "RELATION", id, relationMap(before), relationMap(saved));
        return saved;
    }

    @DeleteMapping("/semantic/relations/{id}")
    public Map<String, Object> deleteRelationById(@PathVariable String id) {
        SemanticRelation before = findDraftRelation(id);
        boolean deleted = registry.deleteRelation(id);
        if (deleted) {
            auditService.recordFieldChanges(ChatBiNextUserContext.get(), "RELATION_DELETE",
                    "RELATION", id, relationMap(before), null);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted", deleted);
        return result;
    }

    @DeleteMapping("/semantic/relations")
    public Map<String, Object> deleteRelation(@RequestBody SemanticRelation relation) {
        boolean deleted = relation != null && registry.deleteRelation(
                relation.getLeftDataset(), relation.getLeftColumn(),
                relation.getRightDataset(), relation.getRightColumn());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted", deleted);
        return result;
    }

    @GetMapping("/semantic/versions")
    public List<Map<String, Object>> versions() {
        return registry.versions();
    }

    @PostMapping("/semantic/versions/submit")
    public Map<String, Object> submit(@RequestBody(required = false) Map<String, Object> body,
                                      @RequestHeader(value = "X-User-Id", required = false) String userHeader,
                                      @RequestHeader(value = "X-User-Name", required = false) String nameHeader) {
        String user = currentUser(userHeader, nameHeader);
        String note = body == null || body.get("note") == null ? "" : String.valueOf(body.get("note"));
        Map<String, Object> submitted = registry.submit(user, note);
        auditService.recordFieldChanges(user, "VERSION_SUBMIT", "VERSION",
                String.valueOf(submitted.get("id")), null, statusMap("PENDING"));
        return submitted;
    }

    @PostMapping("/semantic/versions/{id}/approve")
    public Map<String, Object> approve(@PathVariable String id,
                                       @RequestHeader(value = "X-User-Id", required = false) String userHeader,
                                       @RequestHeader(value = "X-User-Name", required = false) String nameHeader) {
        String user = currentUser(userHeader, nameHeader);
        registry.approve(id, user);
        auditService.recordFieldChanges(user, "VERSION_APPROVE", "VERSION", id,
                statusMap("PENDING"), statusMap("APPROVED"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("approved", true);
        result.put("versionId", id);
        return result;
    }

    @PostMapping("/semantic/versions/{id}/publish")
    public Map<String, Object> publishVersion(@PathVariable String id,
                                              @RequestHeader(value = "X-User-Id", required = false) String userHeader,
                                              @RequestHeader(value = "X-User-Name", required = false) String nameHeader) {
        String user = currentUser(userHeader, nameHeader);
        registry.publishVersion(id, user);
        auditService.recordFieldChanges(user, "VERSION_PUBLISH", "VERSION", id,
                statusMap("APPROVED"), statusMap("PUBLISHED"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("published", true);
        result.put("versionId", id);
        return result;
    }

    @GetMapping("/semantic/versions/{id}/diff")
    public Map<String, Object> diff(@PathVariable String id) {
        return diffService.diff(registry.model(), registry.versionModel(id));
    }

    @PostMapping("/semantic/versions/publish")
    public Map<String, Object> publish(@RequestBody(required = false) Map<String, Object> body,
                                       @RequestHeader(value = "X-User-Id", required = false) String userHeader,
                                       @RequestHeader(value = "X-User-Name", required = false) String nameHeader) {
        String note = body == null || body.get("note") == null ? "" : String.valueOf(body.get("note"));
        return registry.publish(currentUser(userHeader, nameHeader), note);
    }

    @PostMapping("/semantic/versions/{id}/rollback")
    public Map<String, Object> rollback(@PathVariable String id,
                                        @RequestHeader(value = "X-User-Id", required = false) String userHeader,
                                        @RequestHeader(value = "X-User-Name", required = false) String nameHeader) {
        String user = currentUser(userHeader, nameHeader);
        registry.rollback(id, user);
        auditService.recordFieldChanges(user, "VERSION_ROLLBACK", "VERSION", id,
                statusMap("ARCHIVED"), statusMap("PUBLISHED"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rolledBack", true);
        result.put("versionId", id);
        return result;
    }

    private String currentUser(String userId, String userName) {
        String contextUser = ChatBiNextUserContext.get();
        if (!"unknown".equals(contextUser)) {
            return contextUser;
        }
        if (userId != null && !userId.trim().isEmpty()) {
            return userId;
        }
        if (userName != null && !userName.trim().isEmpty()) {
            return userName;
        }
        return "unknown";
    }

    private SemanticRelation findDraftRelation(String id) {
        for (SemanticRelation relation : registry.draftRelations()) {
            if (id != null && id.equals(relation.getId())) {
                return relation;
            }
        }
        return null;
    }

    private Map<String, Object> statusMap(String status) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", status);
        return map;
    }

    private Map<String, Object> datasetMap(SemanticDataset dataset) {
        if (dataset == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", dataset.getCode());
        map.put("name", dataset.getName());
        map.put("domain", dataset.getDomain());
        map.put("schema", dataset.getSchema());
        map.put("table", dataset.getTable());
        map.put("description", dataset.getDescription());
        map.put("keywords", dataset.getKeywords());
        map.put("defaultColumns", dataset.getDefaultColumns());
        map.put("columns", dataset.getColumns());
        return map;
    }

    private Map<String, Object> relationMap(SemanticRelation relation) {
        if (relation == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("leftDataset", relation.getLeftDataset());
        map.put("leftColumn", relation.getLeftColumn());
        map.put("rightDataset", relation.getRightDataset());
        map.put("rightColumn", relation.getRightColumn());
        map.put("joinType", relation.getJoinType());
        map.put("cardinality", relation.getCardinality());
        return map;
    }

    @GetMapping("/audit/fields")
    public List<Map<String, Object>> auditFields(
            @RequestParam(required = false, defaultValue = "100") int limit) {
        return auditService.fields(limit);
    }

    @GetMapping("/semantic/schema/tables")
    public List<Map<String, Object>> schemaTables(@RequestParam(required = false) String keyword) {
        return schemaService.tables(keyword);
    }

    @GetMapping("/semantic/schema/columns")
    public List<Map<String, Object>> schemaColumns(
            @RequestParam(required = false) String schema,
            @RequestParam String table) {
        return schemaService.columns(schema, table);
    }

    @PostMapping("/semantic/datasets")
    public SemanticDataset createDataset(@RequestBody SemanticDataset dataset) {
        validateDataset(dataset);
        SemanticDataset saved = registry.upsertDataset(dataset);
        auditService.recordFieldChanges(ChatBiNextUserContext.get(), "DATASET_CREATE",
                "DATASET", saved.getCode(), null, datasetMap(saved));
        return saved;
    }

    @PutMapping("/semantic/datasets/{code}")
    public SemanticDataset updateDataset(@PathVariable String code,
                                         @RequestBody SemanticDataset dataset) {
        if (dataset == null) {
            throw new IllegalArgumentException("数据集不能为空");
        }
        SemanticDataset before = registry.draftDataset(code);
        dataset.setCode(code);
        validateDataset(dataset);
        SemanticDataset saved = registry.upsertDataset(dataset);
        auditService.recordFieldChanges(ChatBiNextUserContext.get(), "DATASET_UPDATE",
                "DATASET", code, datasetMap(before), datasetMap(saved));
        return saved;
    }

    @DeleteMapping("/semantic/datasets/{code}")
    public Map<String, Object> deleteDataset(@PathVariable String code) {
        SemanticDataset before = registry.draftDataset(code);
        boolean deleted = registry.deleteDataset(code);
        if (deleted) {
            auditService.recordFieldChanges(ChatBiNextUserContext.get(), "DATASET_DELETE",
                    "DATASET", code, datasetMap(before), null);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted", deleted);
        result.put("code", code);
        return result;
    }

    private void validateDataset(SemanticDataset dataset) {
        if (dataset == null || isBlank(dataset.getCode())) {
            throw new IllegalArgumentException("数据集编码不能为空");
        }
        if (isBlank(dataset.getName())) {
            throw new IllegalArgumentException("数据集名称不能为空");
        }
        if (isBlank(dataset.getTable())) {
            throw new IllegalArgumentException("物理表名不能为空");
        }
        if (dataset.getColumns() == null || dataset.getColumns().isEmpty()) {
            throw new IllegalArgumentException("至少需要一个字段");
        }
        for (SemanticDataset existing : registry.draftDatasets()) {
            if (existing.getTable() != null && dataset.getTable() != null
                    && existing.getTable().equalsIgnoreCase(dataset.getTable())
                    && !existing.getCode().equalsIgnoreCase(dataset.getCode())) {
                throw new IllegalArgumentException("物理表已被数据集 "
                        + existing.getCode() + " 使用");
            }
        }
        for (int i = 0; i < dataset.getColumns().size(); i++) {
            if (isBlank(dataset.getColumns().get(i).getName())) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 个字段缺少物理列名");
            }
        }
        String schema = isBlank(dataset.getSchema()) ? "LCQD" : dataset.getSchema();
        if (!schemaService.tableExists(schema, dataset.getTable())) {
            throw new IllegalArgumentException("物理表不存在: " + schema + "." + dataset.getTable());
        }
        for (int i = 0; i < dataset.getColumns().size(); i++) {
            String column = dataset.getColumns().get(i).getName();
            if (!schemaService.columnExists(schema, dataset.getTable(), column)) {
                throw new IllegalArgumentException("物理字段不存在: "
                        + dataset.getTable() + "." + column);
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> badRequest(IllegalArgumentException e) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", false);
        result.put("message", e.getMessage());
        return result;
    }

    @PostMapping("/sql/validate")
    public GuardResult validate(@RequestBody Map<String, Object> body) {
        String sql = body == null ? null : String.valueOf(body.get("sql"));
        return guard.validate(sql, registry.allowedTables());
    }

    @PostMapping("/sql/repair")
    public RepairResult repair(@RequestBody Map<String, Object> body) {
        String question = body == null ? null : String.valueOf(body.get("question"));
        String sql = body == null ? null : String.valueOf(body.get("sql"));
        String error = body == null ? null : String.valueOf(body.get("error"));
        RepairResult result = repairService.repair(question, sql, error);
        return result == null ? new RepairResult() : result;
    }

    @PostMapping("/benchmark/compare")
    public Map<String, Object> compare(@RequestBody Map<String, Object> body) {
        String base = body == null ? null : String.valueOf(body.get("baseQuestion"));
        String variant = body == null ? null : String.valueOf(body.get("variantQuestion"));
        return compareService.compare(base, variant);
    }
}
