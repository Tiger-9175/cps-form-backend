package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.BusinessTagMapper;
import avicit.form.datagovernance.entity.BusinessTag;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 业务标签 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现
 * （save/updateById/removeById/getById/list/page），
 * 通过 {@link #baseMapper} 委托自定义查询。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
@Service
@DS("lcqd")
public class BusinessTagService
        extends BaseServiceImpl<BusinessTagMapper, BusinessTag>
        implements IBusinessTagService {

    @Override
    public List<BusinessTag> findByCondition(String tagType, String keyword) {
        return baseMapper.findByCondition(tagType, keyword);
    }
}
