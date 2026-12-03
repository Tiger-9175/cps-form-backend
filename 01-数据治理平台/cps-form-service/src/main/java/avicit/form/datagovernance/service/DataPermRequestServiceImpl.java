package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DataPermRequestDao;
import avicit.form.datagovernance.entity.DataPermRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 数据权限申请 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现。
 * 通过注入 {@link DataPermRequestDao} 实现权限申请相关业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class DataPermRequestServiceImpl
        extends BaseServiceImpl<DataPermRequestDao, DataPermRequest>
        implements IDataPermRequestService {

    private static final Logger log = LoggerFactory.getLogger(DataPermRequestServiceImpl.class);

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    /** 提交权限申请 */
    @Override
    public DataPermRequest submit(DataPermRequest request) {
        if (request.getApplicant() == null || request.getApplicant().trim().isEmpty()) {
            throw new IllegalArgumentException("申请人不能为空");
        }
        if (request.getObjectType() == null) {
            throw new IllegalArgumentException("申请对象类型不能为空");
        }
        if ("TABLE".equals(request.getObjectType()) && (request.getTableName() == null || request.getTableName().trim().isEmpty())) {
            throw new IllegalArgumentException("表级申请必须指定目标表");
        }
        if ("DOMAIN".equals(request.getObjectType()) && request.getDomainId() == null) {
            throw new IllegalArgumentException("域级申请必须指定目标域ID");
        }
        request.setStatus("PENDING");
        request.setCreateTime(DATE_FMT.format(new Date()));
        baseMapper.insert(request);
        log.info("权限申请已提交, applicant={}, objectType={}, id={}",
                request.getApplicant(), request.getObjectType(), request.getId());
        return request;
    }

    /** 查询我的申请 */
    @Override
    public List<DataPermRequest> findByApplicant(String applicant) {
        if (applicant == null || applicant.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return baseMapper.findByApplicant(applicant);
    }

    /** 按申请人和状态查询 */
    @Override
    public List<DataPermRequest> findByApplicantAndStatus(String applicant, String status) {
        return baseMapper.findByApplicantAndStatus(applicant, status);
    }

    /** 查询所有申请（管理端） */
    @Override
    public List<DataPermRequest> findAll() {
        return baseMapper.findAll();
    }

    /** 根据ID查询 */
    @Override
    public DataPermRequest findById(Long id) {
        return baseMapper.findById(id);
    }

    /** 审批回写（外部流程引擎调用） */
    @Override
    public void reviewResult(Long id, String status, String reviewer, String reviewComment) {
        DataPermRequest req = baseMapper.findById(id);
        if (req == null) {
            throw new IllegalArgumentException("申请记录不存在: " + id);
        }
        if (!"PENDING".equals(req.getStatus())) {
            throw new IllegalStateException("申请状态非PENDING，无法审批: " + req.getStatus());
        }
        baseMapper.updateReviewResult(id, status, reviewer, reviewComment);
        log.info("权限申请审批回写, id={}, status={}, reviewer={}", id, status, reviewer);
    }

    /** 检查用户是否对某对象有有效审批 */
    @Override
    public boolean hasActiveApproval(String applicant, String objectType, String targetRef) {
        return baseMapper.countApprovedByApplicant(applicant, objectType, targetRef) > 0;
    }

    /**
     * 查询我的权限列表（V3.8.0）
     * <p>返回已审批通过且未过期的权限记录，分页。</p>
     * @param applicant 申请人
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页权限列表
     */
    @Override
    public PageResult<DataPermRequest> getMyPermissions(String applicant, int pageNum, int pageSize) {
        if (applicant == null || applicant.trim().isEmpty()) {
            return new PageResult<>(Collections.emptyList(), 0, pageNum, pageSize);
        }
        int offset = (pageNum - 1) * pageSize;
        List<DataPermRequest> records = baseMapper.findApprovedByApplicant(applicant, offset, pageSize);
        int total = baseMapper.countApprovedByApplicantTotal(applicant);
        return new PageResult<>(records, total, pageNum, pageSize);
    }
}
