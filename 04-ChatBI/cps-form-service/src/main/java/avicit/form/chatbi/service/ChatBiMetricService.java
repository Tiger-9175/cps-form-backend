package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiProperties;
import avicit.form.chatbi.dao.ChatBiMetricVersionDao;
import avicit.form.chatbi.dao.ChatBiSemMetricDao;
import avicit.form.chatbi.entity.ChatBiMetricVersion;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 指标字典管理：CRUD + 接口字段预览；保存后刷新语义缓存。 */
@Service
public class ChatBiMetricService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiMetricService.class);

    private final ChatBiSemMetricDao metricDao;
    private final ChatBiMetricVersionDao versionDao;
    private final ChatBiSemanticCacheService cache;
    private final ChatBiApiExecutor apiExecutor;
    private final ChatBiProperties props;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiMetricService(ChatBiSemMetricDao metricDao,
                               ChatBiMetricVersionDao versionDao,
                               ChatBiSemanticCacheService cache,
                               ChatBiApiExecutor apiExecutor,
                               ChatBiProperties props) {
        this.metricDao = metricDao;
        this.versionDao = versionDao;
        this.cache = cache;
        this.apiExecutor = apiExecutor;
        this.props = props;
    }

    public List<ChatBiSemMetric> list() {
        return metricDao.findAll();
    }

    /** 直接应用（审批通过/回滚内部使用）；管理端提交请走 {@link #submitDraft}。 */
    public void save(ChatBiSemMetric m, ChatBiUser user) {
        ChatBiSemMetric normalized = normalize(m);
        normalized.setUpdateBy(user == null ? null : user.getUserId());
        if (metricDao.findByName(normalized.getMetricName()) != null) {
            metricDao.update(normalized);
        } else {
            normalized.setCreateBy(user == null ? null : user.getUserId());
            metricDao.insert(normalized);
        }
        cache.load();
        log.info("ChatBI metric saved: {} ({})", normalized.getMetricName(), normalized.getSource());
    }

    /** 保存变更草稿：只写版本快照，不修改线上指标，等待审批。 */
    public ChatBiMetricVersion submitDraft(ChatBiSemMetric m, ChatBiUser user) {
        ChatBiSemMetric normalized = normalize(m);
        ChatBiMetricVersion version = new ChatBiMetricVersion();
        version.setMetricName(normalized.getMetricName());
        version.setMetricCode(normalized.getMetricCode());
        version.setStatus("PENDING");
        try {
            version.setSnapshotJson(objectMapper.writeValueAsString(normalized));
        } catch (Exception e) {
            throw new IllegalStateException("指标快照序列化失败", e);
        }
        version.setChangeSummary(cut(trimToNull(m.getChangeSummary()), 500, "变更说明"));
        version.setApplicantId(user == null ? null : user.getUserId());
        version.setApplicantName(user == null ? null : user.getUserName());

        // 同指标名已有待审批草稿时直接覆盖该草稿，避免产生多条过期 PENDING 版本
        ChatBiMetricVersion pending = findPendingByName(normalized.getMetricName());
        if (pending != null) {
            version.setId(pending.getId());
            version.setVersionNo(pending.getVersionNo());
            versionDao.updatePending(version);
            log.info("ChatBI metric pending draft updated: {} v{} by {}",
                    version.getMetricName(), version.getVersionNo(),
                    user == null ? "-" : user.getUserId());
            return version;
        }

        version.setVersionNo(versionDao.nextVersionNo(normalized.getMetricName()));
        versionDao.insert(version);
        log.info("ChatBI metric draft submitted: {} v{} by {}",
                version.getMetricName(), version.getVersionNo(),
                user == null ? "-" : user.getUserId());
        return version;
    }

    private ChatBiMetricVersion findPendingByName(String metricName) {
        for (ChatBiMetricVersion v : versionDao.findByMetricName(metricName)) {
            if ("PENDING".equals(v.getStatus())) {
                return v;
            }
        }
        return null;
    }

    public List<ChatBiMetricVersion> listPending() {
        return versionDao.findPending();
    }

    public List<ChatBiMetricVersion> listVersions(String metricName) {
        String name = trimToNull(metricName);
        if (name == null) {
            throw new IllegalArgumentException("指标名不能为空");
        }
        return versionDao.findByMetricName(name);
    }

    /** 审批通过：把快照写回指标字典并刷新缓存。 */
    public ChatBiMetricVersion approve(Long versionId, ChatBiUser user, String comment) {
        ChatBiMetricVersion version = requirePending(versionId);
        ChatBiSemMetric snapshot = readSnapshot(version);
        if (props.getGovernance() != null && props.getGovernance().isRequireOwner()
                && (snapshot.getDataOwner() == null || snapshot.getDataOwner().trim().isEmpty())) {
            throw new IllegalArgumentException("指标未配置数据 owner，禁止审批通过");
        }
        save(snapshot, user);
        versionDao.updateStatus(versionId, "APPROVED",
                user == null ? null : user.getUserId(),
                user == null ? null : user.getUserName(),
                trimToNull(comment));
        return versionDao.findById(versionId);
    }

    /** 驳回：只更新版本状态，不触碰线上指标。 */
    public ChatBiMetricVersion reject(Long versionId, ChatBiUser user, String comment) {
        requirePending(versionId);
        versionDao.updateStatus(versionId, "REJECTED",
                user == null ? null : user.getUserId(),
                user == null ? null : user.getUserName(),
                trimToNull(comment));
        return versionDao.findById(versionId);
    }

    /** 回滚：把历史快照重新应用，并生成一条新的已通过版本。 */
    public ChatBiMetricVersion rollback(Long versionId, ChatBiUser user) {
        ChatBiMetricVersion source = versionDao.findById(versionId);
        if (source == null) {
            throw new IllegalArgumentException("版本不存在: " + versionId);
        }
        if (!"APPROVED".equals(source.getStatus())) {
            throw new IllegalArgumentException("只能回滚已审批通过的版本");
        }
        ChatBiSemMetric snapshot = readSnapshot(source);
        save(snapshot, user);

        ChatBiMetricVersion version = new ChatBiMetricVersion();
        version.setMetricName(source.getMetricName());
        version.setMetricCode(source.getMetricCode());
        version.setVersionNo(versionDao.nextVersionNo(source.getMetricName()));
        version.setStatus("APPROVED");
        version.setSnapshotJson(source.getSnapshotJson());
        version.setChangeSummary("回滚到 v" + source.getVersionNo());
        version.setApplicantId(user == null ? null : user.getUserId());
        version.setApplicantName(user == null ? null : user.getUserName());
        version.setApproverId(user == null ? null : user.getUserId());
        version.setApproverName(user == null ? null : user.getUserName());
        version.setApproveTime(new Date());
        version.setCommentText("回滚到 v" + source.getVersionNo());
        versionDao.insert(version);
        return version;
    }

    private ChatBiMetricVersion requirePending(Long versionId) {
        if (versionId == null) {
            throw new IllegalArgumentException("版本ID不能为空");
        }
        ChatBiMetricVersion version = versionDao.findById(versionId);
        if (version == null) {
            throw new IllegalArgumentException("版本不存在: " + versionId);
        }
        if (!"PENDING".equals(version.getStatus())) {
            throw new IllegalArgumentException("该版本不是待审批状态: " + version.getStatus());
        }
        return version;
    }

    private ChatBiSemMetric readSnapshot(ChatBiMetricVersion version) {
        if (isBlank(version.getSnapshotJson())) {
            throw new IllegalArgumentException("版本快照为空: " + version.getId());
        }
        try {
            return objectMapper.readValue(version.getSnapshotJson(), ChatBiSemMetric.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("版本快照解析失败: " + version.getId(), e);
        }
    }

    /** 指标字段校验与归一化（不改库）。 */
    private ChatBiSemMetric normalize(ChatBiSemMetric m) {
        if (m == null || isBlank(m.getMetricName()) || m.getMetricName().trim().length() > 100) {
            throw new IllegalArgumentException("指标名必填且不超过100字符");
        }
        String name = m.getMetricName().trim();
        String source = m.getSource() == null ? "" : m.getSource().trim().toUpperCase();
        if (!"SQL".equals(source) && !"API".equals(source)) {
            throw new IllegalArgumentException("来源必须是 SQL 或 API");
        }
        if ("API".equals(source)) {
            if (isBlank(m.getEndpoint())) {
                throw new IllegalArgumentException("API 来源的指标必须填写接口地址，{month} 为月份占位符");
            }
            if (!m.getEndpoint().trim().startsWith("http")) {
                throw new IllegalArgumentException("接口地址必须以 http 开头");
            }
            m.setDatasource(null);
        } else {
            String sql = ChatBiSqlGuard.validate(m.getExpr());
            m.setExpr(sql);
            String ds = trimToNull(m.getDatasource());
            if (ds == null) {
                ds = "lcqd";
            }
            if (!ds.matches("lcqd|dg|rs")) {
                throw new IllegalArgumentException("SQL 数据源必须是 lcqd/dg/rs");
            }
            m.setDatasource(ds);
        }
        String code = trimToNull(m.getMetricCode());
        if (code != null) {
            if (!code.matches("^[A-Za-z0-9_.-]{1,64}$")) {
                throw new IllegalArgumentException("指标编码只能包含字母/数字/下划线/中划线/点，且不超过64字符");
            }
            for (ChatBiSemMetric exist : metricDao.findAll()) {
                if (code.equalsIgnoreCase(exist.getMetricCode())
                        && !name.equalsIgnoreCase(exist.getMetricName())) {
                    throw new IllegalArgumentException("指标编码已被「" + exist.getMetricName() + "」占用: " + code);
                }
            }
            for (ChatBiMetricVersion pending : versionDao.findPending()) {
                if (code.equalsIgnoreCase(pending.getMetricCode())
                        && !name.equalsIgnoreCase(pending.getMetricName())) {
                    throw new IllegalArgumentException("指标编码已被待审批指标「" + pending.getMetricName() + "」占用: " + code);
                }
            }
        }

        m.setMetricName(name);
        m.setMetricCode(code);
        m.setSource(source);
        m.setDomain(cut(trimToNull(m.getDomain()), 64, "业务域"));
        m.setUnit(cut(trimToNull(m.getUnit()), 32, "单位"));
        m.setSampleQuestions(cut(trimToNull(m.getSampleQuestions()), 1000, "典型问法"));
        m.setColumnMapping(cut(trimToNull(m.getColumnMapping()), 500, "字段映射"));
        m.setDescription(cut(trimToNull(m.getDescription()), 500, "描述"));
        m.setSynonyms(cut(trimToNull(m.getSynonyms()), 500, "同义词"));
        m.setDimensions(cut(trimToNull(m.getDimensions()), 500, "维度"));
        m.setTimeField(cut(trimToNull(m.getTimeField()), 64, "时间字段"));
        m.setGranularity(cut(trimToNull(m.getGranularity()), 64, "时间粒度"));
        m.setFilters(cut(trimToNull(m.getFilters()), 1000, "过滤条件"));
        m.setParamMapping(cut(trimToNull(m.getParamMapping()), 1000, "参数映射"));
        m.setResultRoles(cut(trimToNull(m.getResultRoles()), 500, "结果角色"));
        m.setDefaults(cut(trimToNull(m.getDefaults()), 1000, "缺省口径"));
        m.setFreshness(cut(trimToNull(m.getFreshness()), 64, "数据时效"));
        m.setDataOwner(cut(trimToNull(m.getDataOwner()), 64, "口径负责人"));
        m.setExpr(trimToNull(m.getExpr()));
        m.setEndpoint(trimToNull(m.getEndpoint()));
        return m;
    }

    public void delete(String metricName, ChatBiUser user) {
        if (isBlank(metricName)) {
            throw new IllegalArgumentException("指标名不能为空");
        }
        int n = metricDao.deleteByName(metricName.trim());
        if (n == 0) {
            throw new IllegalArgumentException("指标不存在: " + metricName);
        }
        cache.load();
        log.info("ChatBI metric deleted: {} by {}", metricName, user == null ? "-" : user.getUserId());
    }

    /** 指标接口探活：真实调用一次 ENDPOINT，返回耗时/列/行数与样例。 */
    public Map<String, Object> testMetric(String metricName) {
        String name = trimToNull(metricName);
        if (name == null) {
            throw new IllegalArgumentException("指标名不能为空");
        }
        ChatBiSemMetric metric = null;
        for (ChatBiSemMetric m : list()) {
            if (name.equals(m.getMetricName())) {
                metric = m;
                break;
            }
        }
        if (metric == null) {
            throw new IllegalArgumentException("指标不存在: " + name);
        }
        if (!"API".equalsIgnoreCase(metric.getSource())) {
            throw new IllegalArgumentException("该指标来源不是 API，无法探活");
        }
        if (trimToNull(metric.getEndpoint()) == null) {
            throw new IllegalArgumentException("指标未配置 ENDPOINT");
        }
        long start = System.currentTimeMillis();
        ChatBiApiExecutor.ApiOutcome outcome = apiExecutor.previewFields(metric);
        long latency = System.currentTimeMillis() - start;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("metricName", metric.getMetricName());
        result.put("endpoint", metric.getEndpoint());
        result.put("latencyMs", latency);
        result.put("columns", outcome.columns);
        result.put("rowCount", outcome.rows.size());
        result.put("sampleRows", outcome.rows.subList(0, Math.min(3, outcome.rows.size())));
        return result;
    }

    /** 接口字段预览：不落库，不应用字段映射，最多返回 3 行样例。 */
    public Map<String, Object> previewFields(String endpoint) {
        String url = trimToNull(endpoint);
        if (url == null) {
            throw new IllegalArgumentException("接口地址不能为空");
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            throw new IllegalArgumentException("接口地址必须以 http:// 或 https:// 开头");
        }
        ChatBiSemMetric tmp = new ChatBiSemMetric();
        tmp.setSource("API");
        tmp.setMetricName("字段预览");
        tmp.setEndpoint(url);
        ChatBiApiExecutor.ApiOutcome outcome = apiExecutor.previewFields(tmp);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fields", outcome.columns);
        r.put("sampleRows", outcome.rows.subList(0, Math.min(3, outcome.rows.size())));
        return r;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String v = s.trim();
        return v.isEmpty() ? null : v;
    }

    private static String cut(String s, int max, String label) {
        if (s == null) {
            return null;
        }
        if (s.length() > max) {
            throw new IllegalArgumentException(label + "长度不能超过" + max + "字符");
        }
        return s;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
