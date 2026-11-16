package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetOwnershipCreateRequest;
import avicit.form.datagovernance.dao.AssetOwnershipDao;
import avicit.form.datagovernance.entity.AssetOwnership;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 资产权属 Service 实现
 *
 * <p>负责业务对象三类权属（归属方/处理方/运营方）的登记、更新、查询。</p>
 *
 * <p><b>注入的 DAO</b>：{@link AssetOwnershipDao}。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@Service
@DS("lcqd")
public class AssetOwnershipServiceImpl implements IAssetOwnershipService {

    private static final Logger log = LoggerFactory.getLogger(AssetOwnershipServiceImpl.class);

    @Autowired
    private AssetOwnershipDao assetOwnershipDao;

    /**
     * 登记资产权属
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetOwnership create(AssetOwnershipCreateRequest request) {
        log.info("登记资产权属, businessObjectId={}", request.getBusinessObjectId());
        Map<String, Object> params = convertToMap(null, request);
        if (params.get("ownershipStatus") == null) {
            params.put("ownershipStatus", "registered");
        }
        assetOwnershipDao.insert(params);
        Long id = (Long) params.get("id");
        log.info("登记资产权属成功, id={}", id);
        AssetOwnership ownership = assetOwnershipDao.findByBusinessObjectId(request.getBusinessObjectId());
        if (ownership == null) {
            throw new DataGovernanceException("权属登记后回查失败, businessObjectId=" + request.getBusinessObjectId());
        }
        return ownership;
    }

    /**
     * 更新资产权属
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AssetOwnershipCreateRequest request) {
        log.info("更新资产权属, id={}", id);
        Map<String, Object> params = convertToMap(id, request);
        assetOwnershipDao.update(params);
    }

    /**
     * 根据业务对象ID查询权属信息
     */
    @Override
    public AssetOwnership getByBusinessObjectId(Long businessObjectId) {
        return assetOwnershipDao.findByBusinessObjectId(businessObjectId);
    }

    /**
     * 分页查询资产权属列表
     */
    @Override
    public PageResult<AssetOwnership> list(Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        Map<String, Object> condition = new HashMap<>();
        int total = assetOwnershipDao.selectCount(condition);
        int offset = (pn - 1) * ps;
        List<AssetOwnership> list = assetOwnershipDao.selectPage(offset, ps, condition);
        return new PageResult<>(list, total, pn, ps);
    }

    // ==================== 私有转换方法 ====================

    /**
     * 将权属登记 DTO 转换为 DAO 参数 Map
     *
     * @param id      权属主键（更新时传入，新增时传 null）
     * @param request 权属登记请求 DTO
     */
    private Map<String, Object> convertToMap(Long id, AssetOwnershipCreateRequest request) {
        Map<String, Object> params = new HashMap<>();
        if (id != null) {
            params.put("id", id);
        }
        params.put("businessObjectId", request.getBusinessObjectId());
        params.put("holdingDeptId", request.getHoldingDeptId());
        params.put("holdingDeptName", request.getHoldingDeptName());
        params.put("holdingUserId", request.getHoldingUserId());
        params.put("holdingUserName", request.getHoldingUserName());
        params.put("processingDeptId", request.getProcessingDeptId());
        params.put("processingDeptName", request.getProcessingDeptName());
        params.put("processingUserId", request.getProcessingUserId());
        params.put("processingUserName", request.getProcessingUserName());
        params.put("operatingDeptId", request.getOperatingDeptId());
        params.put("operatingDeptName", request.getOperatingDeptName());
        params.put("operatingUserId", request.getOperatingUserId());
        params.put("operatingUserName", request.getOperatingUserName());
        params.put("ownershipStatus", request.getOwnershipStatus());
        params.put("ownershipDesc", request.getOwnershipDesc());
        return params;
    }
}
