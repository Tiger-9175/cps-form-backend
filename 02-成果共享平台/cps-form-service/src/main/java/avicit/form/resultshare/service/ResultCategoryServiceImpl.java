package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dto.ResultCategoryCreateRequest;
import avicit.form.resultshare.dto.ResultCategoryResponse;
import avicit.form.resultshare.dto.ResultCategoryUpdateRequest;
import avicit.form.resultshare.dao.ResultCategoryDao;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.entity.ResultCategory;
import avicit.form.resultshare.entity.ResultRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link IResultCategoryService} 实现。
 *
 * <p>树组装策略：一次 {@code selectList()} 拉平后按 {@code parentId} 在内存组树，避免逐节点查询。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Service
public class ResultCategoryServiceImpl
        extends BaseServiceImpl<ResultCategoryDao, ResultCategory>
        implements IResultCategoryService {

    /** 分类树排序：sortNo(null 视为最大) 升序，其次 id 升序 */
    private static final Comparator<ResultCategoryResponse> TREE_COMPARATOR =
            new Comparator<ResultCategoryResponse>() {
                @Override
                public int compare(ResultCategoryResponse a, ResultCategoryResponse b) {
                    long sa = a.getSortNo() == null ? Long.MAX_VALUE : a.getSortNo();
                    long sb = b.getSortNo() == null ? Long.MAX_VALUE : b.getSortNo();
                    if (sa != sb) {
                        return Long.compare(sa, sb);
                    }
                    long ia = a.getId() == null ? Long.MAX_VALUE : a.getId();
                    long ib = b.getId() == null ? Long.MAX_VALUE : b.getId();
                    return Long.compare(ia, ib);
                }
            };

    @Autowired
    private ResultRecordDao resultRecordDao;

    @Override
    @Transactional(readOnly = true)
    public List<ResultCategoryResponse> listAll() {
        List<ResultCategory> all = baseMapper.selectList();
        List<ResultCategoryResponse> out = new ArrayList<ResultCategoryResponse>(all.size());
        for (ResultCategory c : all) {
            out.add(ResultCategoryResponse.from(c));
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultCategoryResponse> tree() {
        List<ResultCategory> all = baseMapper.selectList();
        Map<Long, ResultCategoryResponse> index = new HashMap<Long, ResultCategoryResponse>(all.size() * 2);
        for (ResultCategory c : all) {
            index.put(c.getId(), ResultCategoryResponse.from(c));
        }
        List<ResultCategoryResponse> roots = new ArrayList<ResultCategoryResponse>();
        for (ResultCategory c : all) {
            ResultCategoryResponse node = index.get(c.getId());
            ResultCategoryResponse parent = c.getParentId() == null ? null : index.get(c.getParentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        sortRecursively(roots);
        return roots;
    }

    private void sortRecursively(List<ResultCategoryResponse> nodes) {
        Collections.sort(nodes, TREE_COMPARATOR);
        for (ResultCategoryResponse node : nodes) {
            if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                sortRecursively(node.getChildren());
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ResultCategoryResponse detail(Long id) {
        return ResultCategoryResponse.from(baseMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ResultCategoryCreateRequest request) {
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (isBlank(request.getCategoryCode())) {
            throw new ResultShareException("种类标识不能为空");
        }
        if (isBlank(request.getCategoryName())) {
            throw new ResultShareException("种类名称不能为空");
        }
        if (existsByCode(request.getCategoryCode().trim(), null)) {
            throw new ResultShareException("种类标识已存在: " + request.getCategoryCode());
        }
        ResultCategory e = request.toEntity();
        e.setCategoryCode(request.getCategoryCode().trim());
        long level = deriveLevel(e.getParentId());
        e.setLevelNo(level);
        if (isBlank(e.getStatus())) {
            e.setStatus("ENABLED");
        }
        e.setIsSystem("0");
        if (e.getCanHoldData() == null) {
            e.setCanHoldData(level >= 2 ? "1" : "0");
        }
        if (e.getAllowUserUpload() == null) {
            e.setAllowUserUpload("1");
        }
        if (e.getAllowUserCreate() == null) {
            e.setAllowUserCreate("0");
        }
        baseMapper.insert(e);
        return e.getId();
    }

    private long deriveLevel(Long parentId) {
        if (parentId == null) {
            return 1L;
        }
        ResultCategory parent = baseMapper.selectById(parentId);
        if (parent == null) {
            throw new ResultShareException("父节点不存在: " + parentId);
        }
        long parentLevel = parent.getLevelNo() == null ? 1L : parent.getLevelNo();
        long level = parentLevel + 1;
        if (level > 3) {
            throw new ResultShareException("分类最多 3 层");
        }
        return level;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(Long id, ResultCategoryUpdateRequest request) {
        ResultCategory exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("分类不存在: " + id);
        }
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        // 仅覆盖请求中显式提供的字段（null 保持原值）
        if (request.getCategoryName() != null) {
            exist.setCategoryName(request.getCategoryName());
        }
        if (request.getParentId() != null) {
            if (id.equals(request.getParentId())) {
                throw new ResultShareException("父节点不能为自身");
            }
            exist.setParentId(request.getParentId());
            exist.setLevelNo(deriveLevel(request.getParentId()));
        }
        if (request.getCanHoldData() != null) {
            exist.setCanHoldData(request.getCanHoldData());
        }
        if (request.getAllowUserUpload() != null) {
            exist.setAllowUserUpload(request.getAllowUserUpload());
        }
        if (request.getAllowUserCreate() != null) {
            exist.setAllowUserCreate(request.getAllowUserCreate());
        }
        if (request.getSortNo() != null) {
            exist.setSortNo(request.getSortNo());
        }
        if (request.getStatus() != null) {
            exist.setStatus(request.getStatus());
        }
        if (request.getRemark() != null) {
            exist.setRemark(request.getRemark());
        }
        return baseMapper.updateById(exist) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ResultCategory exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("分类不存在: " + id);
        }
        if ("1".equals(exist.getIsSystem())) {
            throw new ResultShareException("系统预置分类不可删除，请停用");
        }
        if (hasChildren(id) || hasRecords(id)) {
            throw new ResultShareException("该种类存在子节点或关联成果，无法删除");
        }
        return baseMapper.deleteById(id) > 0;
    }

    private boolean hasChildren(Long id) {
        for (ResultCategory c : baseMapper.selectList()) {
            if (id.equals(c.getParentId())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasRecords(Long id) {
        for (ResultRecord r : resultRecordDao.selectList()) {
            if (id.equals(r.getCategoryId()) && !"1".equals(r.getDelFlag())) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCode(String categoryCode, Long excludeId) {
        if (isBlank(categoryCode)) {
            return false;
        }
        String target = categoryCode.trim();
        for (ResultCategory c : baseMapper.selectList()) {
            if (target.equalsIgnoreCase(c.getCategoryCode())
                    && (excludeId == null || !excludeId.equals(c.getId()))) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultCategory> listEnabled() {
        List<ResultCategory> out = new ArrayList<ResultCategory>();
        for (ResultCategory c : baseMapper.selectList()) {
            if ("ENABLED".equalsIgnoreCase(c.getStatus())) {
                out.add(c);
            }
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultCategory> listEnabledByCanHoldData(String canHoldData) {
        List<ResultCategory> out = new ArrayList<ResultCategory>();
        for (ResultCategory c : baseMapper.selectList()) {
            if (!"ENABLED".equalsIgnoreCase(c.getStatus())) {
                continue;
            }
            if (canHoldData == null || canHoldData.equals(c.getCanHoldData())) {
                out.add(c);
            }
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> subtreeIds(Long rootId) {
        List<Long> result = new ArrayList<Long>();
        if (rootId == null) {
            return result;
        }
        List<ResultCategory> all = baseMapper.selectList();
        Map<Long, List<Long>> childrenIndex = new HashMap<Long, List<Long>>();
        boolean rootFound = false;
        for (ResultCategory c : all) {
            if (rootId.equals(c.getId())) {
                rootFound = true;
            }
            List<Long> children = childrenIndex.get(c.getParentId());
            if (children == null) {
                children = new ArrayList<Long>();
                childrenIndex.put(c.getParentId(), children);
            }
            children.add(c.getId());
        }
        if (!rootFound) {
            return result;
        }
        Deque<Long> queue = new ArrayDeque<Long>();
        queue.add(rootId);
        while (!queue.isEmpty()) {
            Long current = queue.poll();
            result.add(current);
            List<Long> children = childrenIndex.get(current);
            if (children != null) {
                for (Long child : children) {
                    queue.add(child);
                }
            }
        }
        return result;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
