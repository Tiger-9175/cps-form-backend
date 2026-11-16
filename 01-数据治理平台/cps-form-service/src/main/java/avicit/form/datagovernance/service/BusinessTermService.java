package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.BusinessTermCreateRequest;
import avicit.form.datagovernance.dto.BusinessTermUpdateRequest;
import avicit.form.datagovernance.dao.BusinessTermDao;
import avicit.form.datagovernance.entity.BusinessTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 业务术语管理服务
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@Service
@DS("lcqd")
public class BusinessTermService {

    private static final Logger log = LoggerFactory.getLogger(BusinessTermService.class);

    @Autowired
    private BusinessTermDao businessTermDao;

    /**
     * 分页查询术语列表
     */
    public PageResult<BusinessTerm> getTermList(Map<String, Object> pageQuery) {
        String status = (String) pageQuery.get("status");
        String keyword = (String) pageQuery.get("keyword");
        Object domainId = pageQuery.get("domainId");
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
        if (domainId != null && !domainId.toString().trim().isEmpty()) {
            params.put("domainId", Long.parseLong(domainId.toString()));
        }
        params.put("offset", offset);
        params.put("limit", pageSize);

        List<BusinessTerm> list = businessTermDao.findPage(params);
        int total = businessTermDao.countPage(params);

        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /**
     * 查询术语详情
     */
    public BusinessTerm getTermDetail(Long id) {
        log.debug("查询术语详情, id={}", id);
        return businessTermDao.findById(id);
    }

    /**
     * 新增术语
     */
    public void addTerm(Map<String, Object> termData) {
        log.info("新增术语, termName={}", termData.get("termName"));
        businessTermDao.insert(termData);
    }

    /**
     * 新增术语（DTO 入参重载）
     * <p>将 DTO 转 Map 后委托给 {@link #addTerm(Map)}，保留原 Map 方法以兼容旧调用。</p>
     *
     * @param request 新增请求 DTO
     */
    public void addTerm(BusinessTermCreateRequest request) {
        Map<String, Object> termData = new HashMap<>();
        termData.put("termCode", request.getTermCode());
        termData.put("termName", request.getTermName());
        termData.put("definition", request.getDefinition());
        termData.put("domainId", request.getDomainId());
        termData.put("status", request.getStatus());
        termData.put("applicant", request.getApplicant());
        termData.put("relatedTables", request.getRelatedTables());
        termData.put("relatedColumns", request.getRelatedColumns());
        addTerm(termData);
    }

    /**
     * 更新术语
     */
    public void updateTerm(Map<String, Object> termData) {
        log.info("更新术语, id={}", termData.get("id"));
        businessTermDao.update(termData);
    }

    /**
     * 更新术语（DTO 入参重载）
     * <p>将 path id 与 DTO 字段合并为 Map 后委托给 {@link #updateTerm(Map)}，保留原 Map 方法以兼容旧调用。</p>
     *
     * @param id      术语主键（来自 path）
     * @param request 更新请求 DTO
     */
    public void updateTerm(Long id, BusinessTermUpdateRequest request) {
        Map<String, Object> termData = new HashMap<>();
        termData.put("id", id);
        termData.put("termCode", request.getTermCode());
        termData.put("termName", request.getTermName());
        termData.put("definition", request.getDefinition());
        termData.put("domainId", request.getDomainId());
        termData.put("status", request.getStatus());
        termData.put("applicant", request.getApplicant());
        termData.put("relatedTables", request.getRelatedTables());
        termData.put("relatedColumns", request.getRelatedColumns());
        updateTerm(termData);
    }

    /**
     * 删除术语
     */
    public void deleteTerm(Long id) {
        log.info("删除术语, id={}", id);
        businessTermDao.delete(id);
    }

    /**
     * 获取已审批通过的术语列表
     */
    public List<BusinessTerm> getApprovedTerms() {
        return businessTermDao.findApprovedList();
    }

    /**
     * 审核通过术语
     */
    public void approveTerm(Long id) {
        log.info("审核通过术语, id={}", id);
        businessTermDao.updateStatus(id, "APPROVED", "SYSTEM", "审核通过");
    }

    /**
     * 驳回术语
     */
    public void rejectTerm(Long id) {
        log.info("驳回术语, id={}", id);
        businessTermDao.updateStatus(id, "REJECTED", "SYSTEM", "已驳回");
    }
}
