package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.AssetCategoryDao;
import avicit.form.datagovernance.entity.AssetCategory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 资产分类目录树服务
 *
 * <p>提供 GB/T 47949 三级分类目录的 CRUD 与树形构建。
 * 供资产目录模块打标使用，打标后通过标签回写通道写入 DG_TABLE_BUSINESS_META。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
@Service
@DS("lcqd")
public class AssetCategoryService {

    @Autowired
    private AssetCategoryDao assetCategoryDao;

    /** 查询全部分类（扁平列表） */
    public List<AssetCategory> getAll() {
        return assetCategoryDao.findAll();
    }

    /** 查询启用的分类（扁平列表） */
    public List<AssetCategory> getEnabled() {
        return assetCategoryDao.findAllEnabled();
    }

    /** 查询启用的分类树（含children） */
    public List<AssetCategory> getEnabledTree() {
        List<AssetCategory> all = assetCategoryDao.findAllEnabled();
        return buildTree(all);
    }

    /** 查询全部分类树（含children，含禁用） */
    public List<AssetCategory> getAllTree() {
        List<AssetCategory> all = assetCategoryDao.findAll();
        return buildTree(all);
    }

    /** 按ID查询 */
    public AssetCategory getById(Long id) {
        return assetCategoryDao.findById(id);
    }

    /** 按 code 查询 */
    public AssetCategory getByCode(String code) {
        return assetCategoryDao.findByCode(code);
    }

    /** 新增 */
    public void create(AssetCategory entity) {
        // 编码唯一性校验
        if (assetCategoryDao.findByCode(entity.getCode()) != null) {
            throw new RuntimeException("分类编码已存在：" + entity.getCode());
        }
        // 父节点存在性校验
        if (entity.getParentId() != null) {
            AssetCategory parent = assetCategoryDao.findById(entity.getParentId());
            if (parent == null) {
                throw new RuntimeException("父节点不存在：" + entity.getParentId());
            }
            // 子节点层级 = 父节点层级 + 1
            entity.setLevelNum(parent.getLevelNum() + 1);
        } else {
            entity.setLevelNum(1);
        }
        if (entity.getEnabled() == null) {
            entity.setEnabled(1);
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        assetCategoryDao.insert(entity);
    }

    /** 更新 */
    public void update(AssetCategory entity) {
        if (entity.getId() == null) {
            throw new RuntimeException("更新时ID不能为空");
        }
        // 父节点存在性校验
        if (entity.getParentId() != null) {
            if (entity.getParentId().equals(entity.getId())) {
                throw new RuntimeException("不能将自身设为父节点");
            }
            AssetCategory parent = assetCategoryDao.findById(entity.getParentId());
            if (parent == null) {
                throw new RuntimeException("父节点不存在：" + entity.getParentId());
            }
            entity.setLevelNum(parent.getLevelNum() + 1);
        } else {
            entity.setLevelNum(1);
        }
        assetCategoryDao.update(entity);
    }

    /** 删除（校验是否有子节点） */
    public void delete(Long id) {
        int childCount = assetCategoryDao.countChildren(id);
        if (childCount > 0) {
            throw new RuntimeException("该分类下有 " + childCount + " 个子节点，请先删除子节点");
        }
        assetCategoryDao.delete(id);
    }

    /**
     * 将扁平列表构建为树形结构
     */
    private List<AssetCategory> buildTree(List<AssetCategory> all) {
        if (all == null || all.isEmpty()) {
            return new ArrayList<>();
        }
        // 根节点：parentId 为 null 的节点
        List<AssetCategory> roots = all.stream()
                .filter(n -> n.getParentId() == null)
                .collect(Collectors.toList());
        // 递归构建子树
        for (AssetCategory root : roots) {
            root.setChildren(findChildren(root.getId(), all));
        }
        return roots;
    }

    private List<AssetCategory> findChildren(Long parentId, List<AssetCategory> all) {
        List<AssetCategory> children = all.stream()
                .filter(n -> parentId.equals(n.getParentId()))
                .collect(Collectors.toList());
        for (AssetCategory child : children) {
            child.setChildren(findChildren(child.getId(), all));
        }
        return children;
    }
}
