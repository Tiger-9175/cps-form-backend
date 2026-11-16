package avicit.form.datagovernance.service;

import avicit.form.datagovernance.annotation.AuditLog;
import avicit.form.datagovernance.dao.DataMaskPolicyDao;
import avicit.form.datagovernance.entity.DataMaskPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数据脱敏策略服务
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
@Service
@DS("lcqd")
public class DataMaskPolicyService {

    private static final Logger log = LoggerFactory.getLogger(DataMaskPolicyService.class);

    @Autowired
    private DataMaskPolicyDao dataMaskPolicyDao;

    /** 查询所有策略 */
    public List<DataMaskPolicy> findAll() {
        return dataMaskPolicyDao.findAll();
    }

    /** 根据ID查询 */
    public DataMaskPolicy findById(Long id) {
        return dataMaskPolicyDao.findById(id);
    }

    /** 根据分级编码查询启用的策略 */
    public DataMaskPolicy findByGradeCode(String gradeCode) {
        return dataMaskPolicyDao.findByGradeCode(gradeCode);
    }

    /** 新增策略 */
    @AuditLog(operationType = "INSERT", detail = "创建脱敏策略")
    public void insert(DataMaskPolicy policy) {
        log.info("新增脱敏策略, policyName={}, gradeCode={}", policy.getPolicyName(), policy.getGradeCode());
        dataMaskPolicyDao.insert(policy);
    }

    /** 更新策略 */
    public void update(DataMaskPolicy policy) {
        log.info("更新脱敏策略, id={}, policyName={}", policy.getId(), policy.getPolicyName());
        dataMaskPolicyDao.update(policy);
    }

    /** 删除策略 */
    public void delete(Long id) {
        log.info("删除脱敏策略, id={}", id);
        dataMaskPolicyDao.delete(id);
    }
}
