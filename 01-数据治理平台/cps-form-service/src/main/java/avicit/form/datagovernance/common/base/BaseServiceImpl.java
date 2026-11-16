package avicit.form.datagovernance.common.base;

import avicit.form.datagovernance.common.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 通用 Service 实现基类
 *
 * <p>基于泛型复用，子类只需指定 Mapper 类型 M 和实体类型 T，
 * 自动获得通用 CRUD 实现。子类可通过 {@code @Autowired} 注入的
 * {@link #baseMapper} 编写自定义查询。</p>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * @Service
 * public class DataApiConfigServiceImpl
 *         extends BaseServiceImpl<DataApiConfigMapper, DataApiConfig>
 *         implements IDataApiConfigService {
 *
 *     public boolean publish(Long id) {
 *         DataApiConfig api = baseMapper.selectById(id);
 *         if (api == null) return false;
 *         api.setStatus("PUBLISHED");
 *         return baseMapper.updateById(api) > 0;
 *     }
 * }
 * }</pre>
 *
 * @param <M> Mapper 类型（须继承 BaseMapper）
 * @param <T> 实体类型
 * @author datagovernance Team
 * @since 2026-07-28
 */
@DS("lcqd")
public abstract class BaseServiceImpl<M extends BaseMapper<T>, T> implements IService<T> {

    /**
     * 由 Spring 注入的具体 Mapper（子类可直接使用）
     */
    @Autowired
    protected M baseMapper;

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean save(T entity) {
        return baseMapper.insert(entity) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean updateById(T entity) {
        return baseMapper.updateById(entity) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean removeById(Long id) {
        return baseMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public T getById(Long id) {
        return baseMapper.selectById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<T> list() {
        return baseMapper.selectList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<T> page(int pageNum, int pageSize) {
        if (pageNum < 1) pageNum = 1;
        if (pageSize < 1) pageSize = 20;
        int offset = (pageNum - 1) * pageSize;
        List<T> items = baseMapper.selectPage(offset, pageSize);
        long total = baseMapper.selectCount();
        return new PageResult<>(items, total, pageNum, pageSize);
    }
}
