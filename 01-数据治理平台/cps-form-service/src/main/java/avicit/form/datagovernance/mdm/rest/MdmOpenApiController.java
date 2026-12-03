package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.mdm.entity.MdmAttributeDef;
import avicit.form.datagovernance.mdm.entity.MdmDomain;
import avicit.form.datagovernance.mdm.dao.MdmDomainDao;
import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.service.MdmDomainService;
import avicit.form.datagovernance.mdm.service.MdmRecordService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 主数据开放接口（2026-11-23）。
 *
 * <p>面向外部系统调用：用<b>业务编码</b>（domainCode / recordCode）定位数据，
 * 而不是内部自增 ID —— 外部系统拿不到也不该依赖 ID。</p>
 *
 * <p>与内部接口 {@code /api/form/mdm/records} 的区别：</p>
 * <ul>
 *   <li>路径使用 domainCode，形如 {@code /open/domains/MATERIAL/records}</li>
 *   <li>返回体只含「可见字段」（IS_VISIBLE=1），隐藏字段不外发</li>
 *   <li>返回 attributesJson 已展开为 attributes 对象，调用方无需再解析字符串</li>
 * </ul>
 *
 * <p><b>未做鉴权</b>：当前按需求只提供「可调用的接口」，密钥/限流待后续接入
 * （DG_API_KEY 机制已存在于数据服务模块）。</p>
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/mdm/open")
public class MdmOpenApiController {

    private static final Logger log = LoggerFactory.getLogger(MdmOpenApiController.class);

    @Autowired
    private MdmDomainService mdmDomainService;

    @Autowired
    private MdmRecordService mdmRecordService;

    // 注意：不要在此直接注入 Dao 调用 —— Controller 上没有 @DS("lcqd")，
    // 直连 Dao 会落到默认数据源，触发 ORA-00942: table or view does not exist。
    // 所有数据访问都经 Service（Service 上有 @DS 注解）。

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 按域编码分页查询主数据。
     *
     * <p>GET /api/form/mdm/open/domains/{domainCode}/records?pageNum=1&amp;pageSize=20&amp;keyword=&amp;status=</p>
     *
     * @param domainCode 主数据域编码
     * @param pageNum    页码，从 1 开始
     * @param pageSize   每页条数（服务端上限 500）
     * @param keyword    编码/名称关键字
     * @param status     状态过滤
     */
    @GetMapping("/domains/{domainCode}/records")
    public ApiResponse<Map<String, Object>> queryRecords(@PathVariable String domainCode,
                                                         @RequestParam(defaultValue = "1") Integer pageNum,
                                                         @RequestParam(defaultValue = "20") Integer pageSize,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String status,
                                        @RequestParam(required = false) Integer mappingVersion) {
        try {
            MdmDomain domain = findDomainByCode(domainCode);
            if (domain == null) {
                return ApiResponse.fail("主数据域不存在: " + domainCode);
            }
            // 2026-11-24：停用的域不再对外开放。
            // 此前只判断域是否存在，实测把域改成停用后接口仍返回全量数据，
            // 语义上等于「停用了但还在供数」。
            if (!isDomainOpen(domain)) {
                return ApiResponse.fail("主数据域「" + domain.getDomainName() + "」已停用，开放接口不可用");
            }
            int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
            int ps = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 500);

            List<MdmRecord> all = mdmRecordService.listRecords(domain.getId(), keyword, status, mappingVersion);
            if (all == null) {
                all = Collections.emptyList();
            }
            int total = all.size();
            int from = Math.min((pn - 1) * ps, total);
            int to = Math.min(from + ps, total);
            List<MdmRecord> page = all.subList(from, to);

            // 只暴露可见字段
            List<String> visibleCodes = visibleAttrCodes(domain.getId());
            List<Map<String, Object>> data = new ArrayList<>();
            for (MdmRecord r : page) {
                data.add(toOpenView(r, visibleCodes));
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("domainCode", domain.getDomainCode());
            result.put("domainName", domain.getDomainName());
            result.put("pageNum", pn);
            result.put("pageSize", ps);
            result.put("total", total);
            result.put("data", data);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("开放接口查询失败, domainCode={}", domainCode, e);
            return ApiResponse.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 按域编码 + 记录编码查单条。
     *
     * <p>GET /api/form/mdm/open/domains/{domainCode}/records/{recordCode}</p>
     */
    @GetMapping("/domains/{domainCode}/records/{recordCode}")
    public ApiResponse<Map<String, Object>> getRecord(@PathVariable String domainCode,
                                                      @PathVariable String recordCode) {
        try {
            MdmDomain domain = findDomainByCode(domainCode);
            if (domain == null) {
                return ApiResponse.fail("主数据域不存在: " + domainCode);
            }
            // 同上：停用域的单条查询也一并关闭
            if (!isDomainOpen(domain)) {
                return ApiResponse.fail("主数据域「" + domain.getDomainName() + "」已停用，开放接口不可用");
            }
            List<MdmRecord> all = mdmRecordService.listRecords(domain.getId(), recordCode, null, null);
            MdmRecord hit = null;
            if (all != null) {
                for (MdmRecord r : all) {
                    if (recordCode.equals(r.getRecordCode())) {
                        hit = r;
                        break;
                    }
                }
            }
            if (hit == null) {
                return ApiResponse.fail("记录不存在: " + recordCode);
            }
            List<String> visibleCodes = visibleAttrCodes(domain.getId());
            return ApiResponse.success(toOpenView(hit, visibleCodes));
        } catch (Exception e) {
            log.error("开放接口查详情失败, domainCode={}, recordCode={}", domainCode, recordCode, e);
            return ApiResponse.fail("查询失败：" + e.getMessage());
        }
    }

    /** 按编码找域（走 Service 的 getDomainByCode，走唯一编码查询而非全表遍历） */
    private MdmDomain findDomainByCode(String domainCode) {
        if (domainCode == null || domainCode.trim().isEmpty()) {
            return null;
        }
        try {
            return mdmDomainService.getDomainByCode(domainCode.trim());
        } catch (Exception e) {
            log.warn("按编码查询主数据域失败: {}", domainCode);
            return null;
        }
    }

    /**
     * 域是否对外开放（2026-11-24 新增）。
     *
     * <p>取值口径来自 {@code DG_MDM_DOMAIN.STATUS}，该列默认值为 {@code 'ENABLED'}，
     * 页面「启用 / 停用」也按 {@code === 'ENABLED'} 判定，此处保持一致。</p>
     *
     * <p>为什么不校验就等于没停用：开放接口原实现只判断「域是否存在」，
     * 实测把域改成停用后 {@code /open/domains/xxx/records} 仍返回全量数据，
     * 等于「停用了但还在供数」。凡是要对外发的数据，状态必须在这里拦。</p>
     *
     * <p>兼容处理：历史上曾出现过 {@code 'ACTIVE'} 写法（早期造数脚本），
     * 也视为开放，避免旧数据加上校验后突然全部不可用。</p>
     */
    private boolean isDomainOpen(MdmDomain domain) {
        if (domain == null) {
            return false;
        }
        String st = domain.getStatus();
        if (st == null || st.trim().isEmpty()) {
            // 未设置状态时按表默认值 ENABLED 处理，与数据库 DEFAULT 一致
            return true;
        }
        String v = st.trim().toUpperCase();
        return "ENABLED".equals(v) || "ACTIVE".equals(v);
    }

    /** 可见业务字段编码（IS_VISIBLE 为空视为可见） */
    private List<String> visibleAttrCodes(Long domainId) {
        // 必须走 Service（其上有 @DS("lcqd")），直接调 Dao 会落到默认数据源导致 ORA-00942
        List<MdmAttributeDef> attrs = mdmDomainService.getAttributesByDomainId(domainId);
        List<String> codes = new ArrayList<>();
        if (attrs != null) {
            for (MdmAttributeDef a : attrs) {
                Integer vis = a.getIsVisible();
                if ((vis == null || vis == 1) && a.getAttrCode() != null) {
                    codes.add(a.getAttrCode());
                }
            }
        }
        return codes;
    }

    /** 记录 → 外发视图：展开 attributesJson，过滤掉不可见字段 */
    @SuppressWarnings("unchecked")
    private Map<String, Object> toOpenView(MdmRecord r, List<String> visibleCodes) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("recordCode", r.getRecordCode());
        view.put("recordName", r.getRecordName());
        view.put("status", r.getStatus());
        view.put("isGolden", r.getIsGolden());
        view.put("source", r.getSource());
        view.put("updateTime", r.getUpdateTime());
        // 2026-12-03：返回该数据由哪版字段映射产生，消费方可据此判断数据口径是否变化
        view.put("mappingVersion", r.getMappingVersion());

        Map<String, Object> attrs = new LinkedHashMap<>();
        String json = r.getAttributesJson();
        if (json != null && !json.trim().isEmpty()) {
            try {
                Map<String, Object> parsed = objectMapper.readValue(json, Map.class);
                for (String code : visibleCodes) {
                    if (parsed.containsKey(code)) {
                        attrs.put(code, parsed.get(code));
                    }
                }
            } catch (Exception e) {
                log.warn("开放接口解析 attributesJson 失败: recordCode={}", r.getRecordCode());
            }
        }
        view.put("attributes", attrs);
        return view;
    }
}
