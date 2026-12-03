package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.util.MdmUserContext;
import java.util.HashMap;
import com.fasterxml.jackson.databind.ObjectMapper;
import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.dao.MdmSourceViewDao;
import avicit.form.datagovernance.mdm.entity.MdmSourceView;
import avicit.form.datagovernance.mdm.entity.MdmDomain;
import avicit.form.datagovernance.mdm.entity.MdmFieldMapping;
import avicit.form.datagovernance.mdm.entity.MdmMappingVersion;
import avicit.form.datagovernance.mdm.entity.MdmRecordVersion;
import com.fasterxml.jackson.databind.ObjectMapper;
import avicit.form.datagovernance.mdm.entity.MdmSyncLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * MDM 源视图 Service 实现。
 * <p>
 * 提供源视图配置的 CRUD、字段映射管理（先删后插）、同步日志记录
 * 以及基于 SQL 的数据预览与全量抽取。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
@Service
@DS("lcqd")
public class MdmSourceViewServiceImpl implements MdmSourceViewService {

    private static final Logger log = LoggerFactory.getLogger(MdmSourceViewServiceImpl.class);

    @Autowired
    private MdmSourceViewDao mdmSourceViewDao;

    /** 采集写入主数据记录（2026-11-24 新增） */
    @Autowired
    private avicit.form.datagovernance.mdm.dao.MdmRecordDao mdmRecordDao;

    /** 无编码时调域编码规则生成 */
    @Autowired
    private MdmDomainService mdmDomainService;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public MdmSourceView getSourceView(Long id) {
        log.debug("获取源视图, id={}", id);
        return mdmSourceViewDao.findSourceViewById(id);
    }

    @Override
    public List<MdmSourceView> listSourceViewsByDomain(Long domainId) {
        log.debug("查询域下源视图, domainId={}", domainId);
        List<MdmSourceView> list = mdmSourceViewDao.findSourceViewByDomainId(domainId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public List<MdmSourceView> listAllSourceViews() {
        log.debug("查询全部源视图");
        List<MdmSourceView> list = mdmSourceViewDao.findAllSourceViews();
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public MdmSourceView createSourceView(MdmSourceView view) {
        log.info("创建源视图, viewName={}, domainId={}", view.getViewName(), view.getDomainId());
        mdmSourceViewDao.insertSourceView(view);
        return view;
    }

    @Override
    public MdmSourceView updateSourceView(MdmSourceView view) {
        log.info("更新源视图, id={}", view.getId());
        mdmSourceViewDao.updateSourceView(view);
        return view;
    }

    @Override
    public void deleteSourceView(Long id) {
        log.info("删除源视图, id={}", id);
        mdmSourceViewDao.deleteSourceView(id);
    }

    @Override
    public void updateSyncStatus(MdmSourceView view) {
        log.info("更新同步状态, id={}, syncStatus={}", view.getId(), view.getLastSyncStatus());
        mdmSourceViewDao.updateSyncStatus(view);
    }

    @Override
    public List<MdmFieldMapping> getMappingsByViewId(Long sourceViewId) {
        log.debug("查询字段映射, sourceViewId={}", sourceViewId);
        List<MdmFieldMapping> list = mdmSourceViewDao.findMappingsByViewId(sourceViewId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMappings(Long sourceViewId, List<MdmFieldMapping> mappings) {
        log.info("保存字段映射, sourceViewId={}, count={}", sourceViewId,
                 mappings != null ? mappings.size() : 0);

        // ① 先取旧映射，判定内容是否真的有变化
        //    只重新保存、内容完全相同时不升版，避免产生大量空版本
        List<MdmFieldMapping> old = mdmSourceViewDao.findMappingsByViewId(sourceViewId);
        String oldSig = mappingsSignature(old);
        String newSig = mappingsSignature(mappings);
        boolean changed = !oldSig.equals(newSig);
        boolean firstConfig = (old == null || old.isEmpty())
                && (mappings != null && !mappings.isEmpty());

        // ② 落库新映射
        mdmSourceViewDao.deleteMappingsByViewId(sourceViewId);
        String op = MdmUserContext.currentUser();
        if (mappings != null && !mappings.isEmpty()) {
            for (MdmFieldMapping mapping : mappings) {
                mapping.setSourceViewId(sourceViewId);
                mapping.setCreateBy(op);
                mapping.setUpdateBy(op);
                mdmSourceViewDao.insertMapping(mapping);
            }
        }

        // ③ 无实际变化 → 不升版
        if (!changed) {
            return;
        }

        MdmSourceView view = mdmSourceViewDao.findSourceViewById(sourceViewId);
        if (view == null) {
            log.warn("视图不存在，跳过映射版本记录, sourceViewId={}", sourceViewId);
            return;
        }
        // 2026-12-03 修正版次基准：
        // 之前以 view.getMappingVersion() 为准，而存量视图在版本化之前就有映射，
        // 该字段被 V5.9_016 初始化为 1 —— 于是第一次改映射直接变成 V2，V1 永远缺档
        // （用户实测：映射版本只看到 V2/V3，没有 V1）。
        // 改为以「历史表已有最大版次」为基准：无记录即 0，首次写入就是 V1。
        Integer maxNo = mdmSourceViewDao.findMaxMappingVersionNo(sourceViewId);
        int current = maxNo == null ? 0 : maxNo;
        int target = current + 1;
        if (firstConfig && current != 0) {
            // 存量视图补档场景：历史表为空但视图有旧映射，V1 会作为首次记录写入
            log.info("视图 {} 无映射历史，本次写入作为 V{}", sourceViewId, target);
        }

        try {
            MdmMappingVersion ver = new MdmMappingVersion();
            ver.setSourceViewId(sourceViewId);
            ver.setDomainId(view.getDomainId());
            ver.setVersionNo(target);
            ver.setMappingsJson(objectMapper.writeValueAsString(
                    mappings == null ? Collections.emptyList() : mappings));
            ver.setMappingCount(mappings == null ? 0 : mappings.size());
            ver.setChangeDesc(buildChangeDesc(old, mappings));
            ver.setCreateBy(op);
            mdmSourceViewDao.insertMappingVersion(ver);
        } catch (Exception e) {
            log.error("写入字段映射版本失败, sourceViewId={}, version={}", sourceViewId, target, e);
            throw new IllegalStateException("写入字段映射版本失败：" + e.getMessage(), e);
        }

        // ④ 回写视图当前版本号（用专用方法，避免 updateSourceView 的全量赋值清空其他字段）
        if (target != current) {
            mdmSourceViewDao.updateMappingVersion(sourceViewId, target);
        }
        log.info("字段映射升版: sourceViewId={}, {} -> {}, 变更: {}",
                sourceViewId, current, target, buildChangeDesc(old, mappings));
    }

    /**
     * 映射集合的内容指纹，用于判断「是否真的有变化」。
     *
     * <p>只取「来源字段 → 目标字段 | 转换表达式」三元组并排序后拼接，
     * 忽略 ID、创建时间等每次保存都会变的字段，避免误判为变更而虚增版本。</p>
     */
    private String mappingsSignature(List<MdmFieldMapping> list) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (MdmFieldMapping m : list) {
            if (m == null) {
                continue;
            }
            parts.add(nz(m.getSourceField()) + "->" + nz(m.getAttrCode()) + "|" + nz(m.getTransformExpr()));
        }
        Collections.sort(parts);
        return String.join(";", parts);
    }

    private String nz(String s) {
        return s == null ? "" : s.trim();
    }

    /** 生成变更说明，如「新增 2 个映射；移除 1 个映射」 */
    private String buildChangeDesc(List<MdmFieldMapping> old, List<MdmFieldMapping> now) {
        int oc = old == null ? 0 : old.size();
        int nc = now == null ? 0 : now.size();
        if (oc == 0 && nc > 0) {
            return "初始配置 " + nc + " 个映射";
        }
        if (nc > oc) {
            return "新增 " + (nc - oc) + " 个映射（" + oc + " → " + nc + "）";
        }
        if (nc < oc) {
            return "移除 " + (oc - nc) + " 个映射（" + oc + " → " + nc + "）";
        }
        return "映射目标或转换调整（数量不变，共 " + nc + " 个）";
    }

    @Override
    public void insertSyncLog(MdmSyncLog syncLog) {
        log.info("插入同步日志, sourceViewId={}, status={}", syncLog.getSourceViewId(), syncLog.getStatus());
        mdmSourceViewDao.insertSyncLog(syncLog);
    }

    @Override
    public List<MdmSyncLog> getSyncLogsByViewId(Long sourceViewId) {
        log.debug("查询同步日志, sourceViewId={}", sourceViewId);
        List<MdmSyncLog> list = mdmSourceViewDao.findSyncLogsByViewId(sourceViewId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public Map<String, Object> previewSourceView(String sql, int limit) {
        log.info("预览源数据, limit={}", limit);
        long start = System.currentTimeMillis();
        List<LinkedHashMap<String, Object>> rows = mdmSourceViewDao.executeQueryLimited(sql, limit);
        List<String> columns = new ArrayList<>();
        if (rows != null && !rows.isEmpty()) {
            columns.addAll(rows.get(0).keySet());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("columns", columns);
        result.put("rows", rows != null ? rows : Collections.emptyList());
        result.put("rowCount", rows != null ? rows.size() : 0);
        result.put("costMs", System.currentTimeMillis() - start);
        return result;
    }

    /**
     * 执行采集：把来源 SQL 的结果按字段映射写入主数据记录。
     *
     * <p><b>刻意不加 {@code @Transactional}（2026-12-01 修复）</b></p>
     *
     * <p>现象：执行抽取时报
     * {@code Transaction rolled back because it has been marked as rollback-only}。</p>
     *
     * <p>原因：本方法原带 {@code @Transactional(rollbackFor = Exception.class)}，
     * 而循环内对每一行做了 {@code try-catch} 以统计 {@code failedRows}
     * （「单行失败不中断整批」）。两者语义冲突 ——</p>
     * <ol>
     *   <li>某行 {@code insertRecord} 抛异常，异常到达事务代理；</li>
     *   <li>代理立即把整个事务标记为 rollback-only（rollbackFor=Exception）；</li>
     *   <li>异常被循环内的 catch 吞掉，方法继续执行并正常返回；</li>
     *   <li>代理尝试 commit，发现 rollback-only，抛 {@code UnexpectedRollbackException}。</li>
     * </ol>
     * <p>结果就是：只要有一行失败，整批数据都写不进去，且报错信息与真实原因
     * （哪一行、为什么失败）完全无关，排查成本很高。</p>
     *
     * <p><b>为什么去掉事务是对的</b>：采集场景要的就是「能写多少写多少」，
     * 失败行记入 failedRows 供人工复核，不应回滚已成功的行。
     * 方法无事务后，每次 Mapper 调用由 Spring 的 SqlSessionTemplate
     * 以独立会话自动提交，单行失败只影响自身。</p>
     *
     * <p><b>如果将来需要「整批原子」</b>：不能靠在该方法上加回 {@code @Transactional}，
     * 必须改为「先全量校验、再统一写入」，且去掉循环内的 try-catch。</p>
     */
    @Override
    public Map<String, Object> executeLoad(Long sourceViewId, String operator) {
        // 2026-12-01：operator 为空时从登录上下文取。
        // 前端 mdmService.executeLoad 曾把默认参数写成 'admin'，
        // 导致同步日志的操作人恒为 admin，与实际登录用户无关（审计失真）。
        // 操作人是审计字段，不能信任前端传值，此处以后端上下文为准。
        if (operator == null || operator.trim().isEmpty()) {
            operator = currentUser();
        }
        log.info("执行采集加载, sourceViewId={}, operator={}", sourceViewId, operator);
        long start = System.currentTimeMillis();
        MdmSourceView view = mdmSourceViewDao.findSourceViewById(sourceViewId);
        if (view == null) {
            throw new IllegalArgumentException("来源视图不存在: " + sourceViewId);
        }
        List<MdmFieldMapping> mappings = mdmSourceViewDao.findMappingsByViewId(sourceViewId);
        if (mappings == null || mappings.isEmpty()) {
            throw new IllegalStateException("该采集视图尚未配置字段映射，无法写入主数据");
        }

        // ===== 2026-12-02 前置校验：记录编码的来源 =====
        // 现象：域未配编码规则时，抽取接口返回 success=true、message「采集完成」，
        //      但 insertedRows=0、failedRows=总行数 —— 用户以为成功，实际一条没写。
        // 原因：循环内每行都走 generateCode → 抛「主数据域 xx 未配置编码规则」，
        //      而该异常被单行 try-catch 吞掉计入 failedRows，方法本身正常返回。
        // 处理：在进入循环前就判断「有没有可用的编码来源」，没有直接报错并给出操作指引，
        //      避免把配置缺失伪装成"部分成功"。
        boolean hasCodeMapping = false;
        boolean hasNameMapping = false;
        for (MdmFieldMapping m : mappings) {
            if (m.getAttrCode() == null) {
                continue;
            }
            String ac = m.getAttrCode().trim();
            if ("recordCode".equalsIgnoreCase(ac)) {
                hasCodeMapping = true;
            } else if ("recordName".equalsIgnoreCase(ac)) {
                hasNameMapping = true;
            }
        }
        if (!hasCodeMapping && mdmDomainService.getCodeRuleByDomainId(view.getDomainId()) == null) {
            // 取域名用于提示（MdmSourceView 上没有 domainName，需回查域）
            String domainLabel = "ID=" + view.getDomainId();
            try {
                MdmDomain d = mdmDomainService.getDomainById(view.getDomainId());
                if (d != null && d.getDomainName() != null) {
                    domainLabel = d.getDomainName();
                }
            } catch (Exception ignore) {
                // 取域名失败不影响主流程，用 ID 兜底
            }
            throw new IllegalStateException(
                    "无法确定记录编码：该采集视图未映射 recordCode 字段，且主数据域「"
                    + domainLabel + "」未配置编码规则。请二选一："
                    + "① 在「字段映射」中把来源列映射到 recordCode；"
                    + "② 到「主数据管理 → 编码规则」为该域配置规则。");
        }

        List<LinkedHashMap<String, Object>> rows = mdmSourceViewDao.executeQuery(view.getSourceSql());

        // 2026-12-03：本次采集使用的字段映射版本号。
        // 每条写入/更新的记录都会打上这个版次，供记录列表筛选与开放接口按版次分发。
        // 视图上为空时按 V1 处理（与建表 DEFAULT 1 一致）。
        final Integer mappingVer = view.getMappingVersion() == null ? Integer.valueOf(1) : view.getMappingVersion();
        int total = rows != null ? rows.size() : 0;
        int inserted = 0;
        int updated = 0;
        int failed = 0;

        for (LinkedHashMap<String, Object> row : rows == null ? new ArrayList<LinkedHashMap<String, Object>>() : rows) {
            try {
                // 按映射把来源列搬到目标字段
                String code = null;
                String name = null;
                Map<String, Object> attrs = new LinkedHashMap<>();
                for (MdmFieldMapping m : mappings) {
                    if (m.getSourceField() == null || m.getAttrCode() == null) {
                        continue;
                    }
                    Object v = row.get(m.getSourceField());
                    // 大小写不敏感兜底：Oracle 返回的列名可能是大写
                    if (v == null) {
                        for (Map.Entry<String, Object> e : row.entrySet()) {
                            if (e.getKey() != null && e.getKey().equalsIgnoreCase(m.getSourceField())) {
                                v = e.getValue();
                                break;
                            }
                        }
                    }
                    String val = v == null ? null : String.valueOf(v);
                    if ("recordCode".equalsIgnoreCase(m.getAttrCode())) {
                        code = val;
                    } else if ("recordName".equalsIgnoreCase(m.getAttrCode())) {
                        name = val;
                    } else {
                        attrs.put(m.getAttrCode(), v);
                    }
                }

                // 编码：优先用映射值；没有则由域编码规则生成
                if (code == null || code.trim().isEmpty()) {
                    code = mdmDomainService.generateCode(view.getDomainId());
                }
                if (name == null || name.trim().isEmpty()) {
                    name = code;
                }

                String attrsJson = objectMapper.writeValueAsString(attrs);

                MdmRecord exist = mdmRecordDao.findRecordByCode(code);
                if (exist != null) {
                    // 2026-12-03：更新前先快照（存旧值 + 旧版次）。
                    // 这样一旦映射升版重新采集，仍能按历史版次回查上一版的数据，
                    // 而不是被静默覆盖（此前采集更新完全不生成快照）。
                    snapshotForCollect(exist, operator);

                    MdmRecord upd = new MdmRecord();
                    upd.setId(exist.getId());
                    upd.setDomainId(view.getDomainId());
                    upd.setRecordCode(code);
                    upd.setRecordName(name);
                    upd.setAttributesJson(attrsJson);
                    upd.setStatus(exist.getStatus() == null ? "ACTIVE" : exist.getStatus());
                    upd.setIsGolden(exist.getIsGolden() == null ? "N" : exist.getIsGolden());
                    upd.setSource(view.getViewName());
                    upd.setDataSource("COLLECT");
                    // 打上当前映射版次，便于按版次筛选与开放接口分发
                    upd.setMappingVersion(mappingVer);
                    upd.setUpdateBy(operator);
                    mdmRecordDao.updateRecord(upd);
                    updated++;
                } else {
                    MdmRecord ins = new MdmRecord();
                    ins.setDomainId(view.getDomainId());
                    ins.setRecordCode(code);
                    ins.setRecordName(name);
                    ins.setAttributesJson(attrsJson);
                    ins.setStatus("ACTIVE");
                    ins.setIsGolden("N");
                    ins.setSource(view.getViewName());
                    ins.setDataSource("COLLECT");
                    ins.setVersion(1);
                    ins.setMappingVersion(mappingVer);
                    ins.setCreateBy(operator);
                    ins.setUpdateBy(operator);
                    mdmRecordDao.insertRecord(ins);
                    inserted++;
                }
            } catch (Exception e) {
                failed++;
                // 同一批里往往多行是同一个原因（如编码规则缺失、字段超长），
                // 只把首条打成 warn，其余降到 debug，避免日志被同一个错误刷屏
                if (failed == 1) {
                    log.warn("采集单行失败(首条, 后续同类只记 debug), sourceViewId={}, 原因: {}",
                            sourceViewId, e.getMessage());
                } else {
                    log.debug("采集单行失败, sourceViewId={}, 原因: {}", sourceViewId, e.getMessage());
                }
            }
        }

        long cost = System.currentTimeMillis() - start;
        // 2026-12-02：区分「全失败」与「部分成功」。
        // 原实现只要 failed>0 就标 PARTIAL，即使 inserted/updated 都是 0 ——
        // 接口仍返回 success=true，用户看到「抽取完成」以为写入成功。
        String status;
        if (failed == 0) {
            status = "SUCCESS";
        } else if (inserted + updated == 0) {
            status = "FAILED";
        } else {
            status = "PARTIAL";
        }

        // 回写视图同步状态 + 记一条同步日志
        try {
            MdmSourceView st = new MdmSourceView();
            st.setId(sourceViewId);
            st.setLastSyncStatus(status);
            st.setLastSyncRowCount((long) (inserted + updated));
            mdmSourceViewDao.updateSyncStatus(st);
        } catch (Exception e) {
            log.warn("回写同步状态失败: {}", e.getMessage());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRows", total);
        result.put("insertedRows", inserted);
        result.put("updatedRows", updated);
        result.put("failedRows", failed);
        result.put("status", status);
        result.put("costMs", cost);
        // 2026-12-02：未映射 recordName 时后端会用编码兜底填名称，
        // 导致列表和详情里「名称」看起来等于「编码」，容易被当成程序 bug。
        // 这里显式回一个 warning，让前端能提示用户补映射。
        if (!hasNameMapping) {
            result.put("warning", "该采集视图未映射 recordName 字段，"
                    + "写入的记录名称将使用编码填充。如需真实名称，请在「字段映射」中补充 recordName。");
        }

        // 记录同步日志（前端「同步日志」入口依赖它）
        try {
            MdmSyncLog syncLog = new MdmSyncLog();
            syncLog.setSourceViewId(sourceViewId);
            syncLog.setDomainId(view.getDomainId());
            syncLog.setSyncType("MANUAL");
            syncLog.setTotalRows((long) total);
            syncLog.setInsertedRows((long) inserted);
            syncLog.setUpdatedRows((long) updated);
            syncLog.setFailedRows((long) failed);
            syncLog.setStatus(status);
            syncLog.setOperator(operator);
            // 2026-12-01：同步日志同时写审计字段（表里有 CREATE_BY/UPDATE_BY）
            syncLog.setCreateBy(operator);
            syncLog.setUpdateBy(operator);
            // 实体里这两个字段是 String，统一格式化成 yyyy-MM-dd HH:mm:ss
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            syncLog.setStartTime(fmt.format(new java.util.Date(start)));
            syncLog.setEndTime(fmt.format(new java.util.Date()));
            mdmSourceViewDao.insertSyncLog(syncLog);
        } catch (Exception e) {
            log.warn("记录同步日志失败: {}", e.getMessage());
        }

        log.info("采集完成, sourceViewId={}, 读取={}, 新增={}, 更新={}, 失败={}, 耗时={}ms",
                sourceViewId, total, inserted, updated, failed, cost);
        return result;
    }

    @Override
    public java.util.List<MdmMappingVersion> listMappingVersions(Long sourceViewId) {
        java.util.List<MdmMappingVersion> list =
                mdmSourceViewDao.findMappingVersionsByViewId(sourceViewId);
        return list != null ? list : java.util.Collections.emptyList();
    }

    @Override
    public MdmMappingVersion getMappingVersion(Long sourceViewId, Integer versionNo) {
        if (sourceViewId == null || versionNo == null) {
            return null;
        }
        return mdmSourceViewDao.findMappingVersion(sourceViewId, versionNo);
    }

    /**
     * 采集更新前生成版本快照（2026-12-03 新增）。
     *
     * <p><b>为什么需要</b>：采集是「按 recordCode upsert」，同一条记录第二次采集会被直接覆盖。
     * 原实现不生成快照 —— 一旦映射配错或重跑，上一版采集的数据永久丢失，无法回退。</p>
     *
     * <p><b>与映射版次的关系</b>：快照记录的是<b>覆盖前</b>的内容与<b>覆盖前</b>的
     * {@code mappingVersion}。因此查「mappingVersion = N 的数据」时：
     * 主表命中当前版；历史版则回查本表拿 N 版时的内容。</p>
     *
     * <p>写快照失败不阻断采集（后续行仍可继续），但会记 error 日志 ——
     * 数据可比快照更重要，不能因为留痕失败而整批放弃。</p>
     *
     * @param old      被覆盖前的记录
     * @param operator 操作人
     */
    private void snapshotForCollect(MdmRecord old, String operator) {
        if (old == null || old.getId() == null) {
            return;
        }
        try {
            MdmRecordVersion ver = new MdmRecordVersion();
            ver.setRecordId(old.getId());
            ver.setVersionNo(old.getVersion() == null ? 1 : old.getVersion());
            ver.setChangeType("COLLECT_UPDATE");
            ver.setChangeUser(operator);
            ver.setDescription("采集更新前快照（映射版本 V"
                    + (old.getMappingVersion() == null ? 1 : old.getMappingVersion()) + "）");
            ver.setAttributesJson(old.getAttributesJson());
            // 关键：存覆盖前所属的映射版次，用于按历史版次回查
            ver.setMappingVersion(old.getMappingVersion() == null ? Integer.valueOf(1) : old.getMappingVersion());
            ver.setCreateBy(operator);
            ver.setUpdateBy(operator);
            mdmRecordDao.insertVersion(ver);
        } catch (Exception e) {
            log.error("采集快照写入失败, recordId={}, 原因: {}", old.getId(), e.getMessage(), e);
        }
    }

    /**
     * 当前操作人（2026-12-01 新增）。
     *
     * <p><b>为什么需要它</b>：前端 {@code mdmService.executeLoad(sourceViewId, operator = 'admin')}
     * 把默认值写死成了 {@code 'admin'}，导致同步日志里所有采集任务的操作人都显示 admin，
     * 与实际登录用户无关 —— 审计上完全失真，且无法追溯到「谁执行了这次采集」。</p>
     *
     * <p><b>为什么不在前端改</b>：前端传什么都可以伪造，操作人属于审计字段，
     * 必须由后端从可信来源获取。前端不再传 operator，后端在此处取。</p>
     *
     * <p>取值顺序与 {@code DataStandardItemServiceImpl#currentUser()} 保持一致：
     * MDC（AuthFilter 注入）→ 请求属性 / X-User-Id 头 → 兜底 {@code SYSTEM}。</p>
     */
    /**
     * 兼容保留：委托到统一入口 {@link MdmUserContext#currentUser()}。
     *
     * <p>2026-12-01：原先本类内有一份完整实现，与 DataStandardItemServiceImpl、
     * MdmUserContext 三处重复。抽到工具类后此处只做委托，避免口径再次分叉。</p>
     */
    private String currentUser() {
        return MdmUserContext.currentUser();
    }

}
