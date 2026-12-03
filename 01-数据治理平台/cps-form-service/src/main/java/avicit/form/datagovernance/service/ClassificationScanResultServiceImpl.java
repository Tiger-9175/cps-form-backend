package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ClassificationScanResultMapper;
import avicit.form.datagovernance.entity.ClassificationScanResult;
import org.springframework.stereotype.Service;

/**
 * 分类扫描结果 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class ClassificationScanResultServiceImpl
        extends BaseServiceImpl<ClassificationScanResultMapper, ClassificationScanResult>
        implements IClassificationScanResultService {
}