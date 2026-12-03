package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dto.DataStandardCatalogCreateRequest;
import avicit.form.datagovernance.dto.DataStandardCatalogUpdateRequest;
import avicit.form.datagovernance.dao.DataStandardCatalogDao;
import avicit.form.datagovernance.entity.DataStandardCatalog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 标准目录 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现；
 * 同时注入旧 {@link DataStandardCatalogDao} 保留原有业务逻辑。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class DataStandardCatalogServiceImpl
        extends BaseServiceImpl<DataStandardCatalogDao, DataStandardCatalog>
        implements IDataStandardCatalogService {

    private static final Logger log = LoggerFactory.getLogger(DataStandardCatalogServiceImpl.class);

    /**
     * 获取目录树
     */
    @Override
    public List<DataStandardCatalog> getCatalogTree() {
        log.debug("查询标准目录树");
        List<DataStandardCatalog> all = baseMapper.selectAll();

        // 构建树结构
        Map<Long, List<DataStandardCatalog>> childrenMap = new HashMap<>();
        List<DataStandardCatalog> roots = new ArrayList<>();

        for (DataStandardCatalog node : all) {
            Long parentId = node.getParentId();

            if (parentId == null) {
                roots.add(node);
            } else {
                childrenMap.computeIfAbsent(parentId, k -> new ArrayList<>()).add(node);
            }
        }

        // 递归组装
        buildTree(roots, childrenMap);
        return roots;
    }

    private void buildTree(List<DataStandardCatalog> nodes, Map<Long, List<DataStandardCatalog>> childrenMap) {
        for (DataStandardCatalog node : nodes) {
            Long id = node.getId();
            List<DataStandardCatalog> children = childrenMap.get(id);
            if (children != null) {
                buildTree(children, childrenMap);
                node.setChildren(children);
            } else {
                node.setChildren(new ArrayList<>());
            }
        }
    }

    /**
     * 分页查询目录
     */
    @Override
    public PageResult<DataStandardCatalog> getCatalogPage(String keyword, int pageNum, int pageSize) {
        List<DataStandardCatalog> list = baseMapper.selectByPage(keyword);
        int total = baseMapper.countByPage(keyword);

        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /**
     * 查询目录详情
     */
    @Override
    public DataStandardCatalog getCatalogDetail(Long id) {
        log.debug("查询标准目录详情, id={}", id);
        return baseMapper.selectById(id);
    }

    /**
     * 按编码查询
     */
    @Override
    public DataStandardCatalog getCatalogByCode(String catalogCode) {
        return baseMapper.selectByCode(catalogCode);
    }

    /**
     * 按父目录ID查询子目录
     */
    @Override
    public List<DataStandardCatalog> getCatalogsByParentId(Long parentId) {
        return baseMapper.selectByParentId(parentId);
    }

    /**
     * 按业务域ID查询
     */
    @Override
    public List<DataStandardCatalog> getCatalogsByDomainId(Long domainId) {
        return baseMapper.selectByDomainId(domainId);
    }

    /**
     * 新增目录
     */
    @Override
    public void addCatalog(DataStandardCatalog catalogData) {
        log.info("新增标准目录, catalogName={}", catalogData.getCatalogName());
        if (catalogData.getStatus() == null || catalogData.getStatus().trim().isEmpty()) {
            catalogData.setStatus("ACTIVE");
        }
        if (catalogData.getSortOrder() == null) {
            catalogData.setSortOrder(0);
        }
        baseMapper.insert(catalogData);
    }

    /**
     * 新增目录（DTO 入参重载）
     * <p>将 DTO 转为 Entity 后委托给 {@link #addCatalog(DataStandardCatalog)}。</p>
     */
    @Override
    public void addCatalog(DataStandardCatalogCreateRequest request) {
        DataStandardCatalog entity = new DataStandardCatalog();
        entity.setCatalogCode(request.getCatalogCode());
        entity.setCatalogName(request.getCatalogName());
        entity.setParentId(request.getParentId());
        entity.setDescription(request.getDescription());
        entity.setSortOrder(request.getSortOrder());
        entity.setStatus(request.getStatus());
        addCatalog(entity);
    }

    /**
     * 更新目录
     */
    @Override
    public void updateCatalog(DataStandardCatalog catalogData) {
        log.info("更新标准目录, id={}", catalogData.getId());
        baseMapper.update(catalogData);
    }

    /**
     * 更新目录（DTO 入参重载）
     * <p>将 path id 与 DTO 字段合并为 Entity 后委托给 {@link #updateCatalog(DataStandardCatalog)}。</p>
     */
    @Override
    public void updateCatalog(Long id, DataStandardCatalogUpdateRequest request) {
        DataStandardCatalog entity = new DataStandardCatalog();
        entity.setId(id);
        entity.setCatalogCode(request.getCatalogCode());
        entity.setCatalogName(request.getCatalogName());
        entity.setParentId(request.getParentId());
        entity.setDescription(request.getDescription());
        entity.setSortOrder(request.getSortOrder());
        entity.setStatus(request.getStatus());
        updateCatalog(entity);
    }

    /**
     * 删除目录（需确保无子目录）
     */
    @Override
    public void deleteCatalog(Long id) {
        log.info("删除标准目录, id={}", id);
        int childCount = baseMapper.countChildren(id);
        if (childCount > 0) {
            throw new DataGovernanceException("该目录下存在 " + childCount + " 个子目录，无法删除");
        }
        baseMapper.delete(id);
    }
}
