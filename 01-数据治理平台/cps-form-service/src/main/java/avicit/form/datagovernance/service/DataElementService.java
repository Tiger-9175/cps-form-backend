package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dao.DataElementDao;
import avicit.form.datagovernance.entity.DataElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数据元管理服务
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Service
@DS("lcqd")
public class DataElementService {

    private static final Logger log = LoggerFactory.getLogger(DataElementService.class);

    @Autowired
    private DataElementDao dataElementDao;

    /** 分页查询数据元列表 */
    public PageResult<DataElement> getList(Map<String, Object> pageQuery) {
        String status = (String) pageQuery.get("status");
        String dataType = (String) pageQuery.get("dataType");
        String keyword = (String) pageQuery.get("keyword");
        int pageNum = pageQuery.get("pageNum") != null ? Integer.parseInt(pageQuery.get("pageNum").toString()) : 1;
        int pageSize = pageQuery.get("pageSize") != null ? Integer.parseInt(pageQuery.get("pageSize").toString()) : 20;
        int offset = (pageNum - 1) * pageSize;

        Map<String, Object> params = new HashMap<>();
        if (status != null && !status.trim().isEmpty()) {
            params.put("status", status.trim());
        }
        if (dataType != null && !dataType.trim().isEmpty()) {
            params.put("dataType", dataType.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            params.put("keyword", keyword.trim());
        }
        params.put("offset", offset);
        params.put("limit", pageSize);

        List<DataElement> list = dataElementDao.findPage(params);
        int total = dataElementDao.countPage(params);

        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /** 查询数据元详情 */
    public DataElement getDetail(Long id) {
        return dataElementDao.findById(id);
    }

    /** 新增数据元 */
    public void add(DataElement element) {
        log.info("新增数据元, chName={}", element.getChName());
        if (element.getStatus() == null || element.getStatus().trim().isEmpty()) {
            element.setStatus("启用");
        }
        dataElementDao.insert(toMap(element));
    }

    /** 更新数据元 */
    public void update(Long id, DataElement element) {
        log.info("更新数据元, id={}", id);
        Map<String, Object> params = toMap(element);
        params.put("id", id);
        dataElementDao.update(params);
    }

    /** 删除数据元 */
    public void delete(Long id) {
        log.info("删除数据元, id={}", id);
        dataElementDao.delete(id);
    }

    private Map<String, Object> toMap(DataElement e) {
        Map<String, Object> m = new HashMap<>();
        m.put("elementCode", e.getElementCode());
        m.put("chName", e.getChName());
        m.put("enName", e.getEnName());
        m.put("definition", e.getDefinition());
        m.put("dataType", e.getDataType());
        m.put("dataFormat", e.getDataFormat());
        m.put("valueDomain", e.getValueDomain());
        m.put("unit", e.getUnit());
        m.put("standardSource", e.getStandardSource());
        m.put("sensitiveLevel", e.getSensitiveLevel());
        m.put("termCode", e.getTermCode());
        m.put("termName", e.getTermName());
        m.put("status", e.getStatus());
        return m;
    }
}
