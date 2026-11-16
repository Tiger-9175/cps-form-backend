package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dao.ReferenceDictDao;
import avicit.form.datagovernance.dao.ReferenceValueDao;
import avicit.form.datagovernance.entity.ReferenceDict;
import avicit.form.datagovernance.entity.ReferenceValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 参考数据管理服务（码表 + 码值）
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Service
@DS("lcqd")
public class ReferenceDataService {

    private static final Logger log = LoggerFactory.getLogger(ReferenceDataService.class);

    @Autowired
    private ReferenceDictDao dictDao;

    @Autowired
    private ReferenceValueDao valueDao;

    // ==================== 码表 ====================

    /** 分页查询码表列表 */
    public PageResult<ReferenceDict> getDictList(Map<String, Object> pageQuery) {
        String status = (String) pageQuery.get("status");
        String keyword = (String) pageQuery.get("keyword");
        int pageNum = pageQuery.get("pageNum") != null ? Integer.parseInt(pageQuery.get("pageNum").toString()) : 1;
        int pageSize = pageQuery.get("pageSize") != null ? Integer.parseInt(pageQuery.get("pageSize").toString()) : 20;
        int offset = (pageNum - 1) * pageSize;

        Map<String, Object> params = new HashMap<>();
        if (status != null && !status.trim().isEmpty()) {
            params.put("status", status.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            params.put("keyword", keyword.trim());
        }
        params.put("offset", offset);
        params.put("limit", pageSize);

        List<ReferenceDict> list = dictDao.findPage(params);
        int total = dictDao.countPage(params);
        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /** 查询码表详情 */
    public ReferenceDict getDictDetail(Long id) {
        return dictDao.findById(id);
    }

    /** 新增码表 */
    public void addDict(ReferenceDict dict) {
        log.info("新增参考数据码表, name={}", dict.getName());
        if (dict.getStatus() == null || dict.getStatus().trim().isEmpty()) {
            dict.setStatus("启用");
        }
        if (dict.getEnabled() == null) {
            dict.setEnabled(1);
        }
        dictDao.insert(dictToMap(dict));
    }

    /** 更新码表 */
    public void updateDict(Long id, ReferenceDict dict) {
        log.info("更新参考数据码表, id={}", id);
        Map<String, Object> params = dictToMap(dict);
        params.put("id", id);
        dictDao.update(params);
    }

    /** 删除码表（级联删除其下码值） */
    public void deleteDict(Long id) {
        log.info("删除参考数据码表, id={}", id);
        valueDao.deleteByDictId(id);
        dictDao.delete(id);
    }

    // ==================== 码值 ====================

    /** 查询码表下码值列表 */
    public List<ReferenceValue> getValueList(Long dictId) {
        return valueDao.findByDictId(dictId);
    }

    /** 查询码值详情 */
    public ReferenceValue getValueDetail(Long id) {
        return valueDao.findById(id);
    }

    /** 新增码值 */
    public void addValue(ReferenceValue value) {
        log.info("新增参考数据码值, name={}", value.getName());
        if (value.getStatus() == null) {
            value.setStatus(1);
        }
        if (value.getSortOrder() == null) {
            value.setSortOrder(0);
        }
        valueDao.insert(valueToMap(value));
    }

    /** 更新码值 */
    public void updateValue(Long id, ReferenceValue value) {
        log.info("更新参考数据码值, id={}", id);
        Map<String, Object> params = valueToMap(value);
        params.put("id", id);
        valueDao.update(params);
    }

    /** 删除码值 */
    public void deleteValue(Long id) {
        log.info("删除参考数据码值, id={}", id);
        valueDao.delete(id);
    }

    // ==================== 转换工具 ====================

    private Map<String, Object> dictToMap(ReferenceDict d) {
        Map<String, Object> m = new HashMap<>();
        m.put("code", d.getCode());
        m.put("name", d.getName());
        m.put("systemCode", d.getSystemCode());
        m.put("systemName", d.getSystemName());
        m.put("description", d.getDescription());
        m.put("status", d.getStatus());
        m.put("enabled", d.getEnabled());
        m.put("effectiveDate", d.getEffectiveDate());
        return m;
    }

    private Map<String, Object> valueToMap(ReferenceValue v) {
        Map<String, Object> m = new HashMap<>();
        m.put("dictId", v.getDictId());
        m.put("code", v.getCode());
        m.put("name", v.getName());
        m.put("enName", v.getEnName());
        m.put("description", v.getDescription());
        m.put("status", v.getStatus());
        m.put("sortOrder", v.getSortOrder());
        m.put("effectiveDate", v.getEffectiveDate());
        m.put("expireDate", v.getExpireDate());
        return m;
    }
}
