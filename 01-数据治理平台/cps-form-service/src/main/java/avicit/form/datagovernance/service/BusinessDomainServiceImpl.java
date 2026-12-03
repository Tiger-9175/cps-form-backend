package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.annotation.AuditLog;
import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dto.BusinessDomainCreateRequest;
import avicit.form.datagovernance.dto.BusinessDomainUpdateRequest;
import avicit.form.datagovernance.dto.NodeTypeEnum;
import avicit.form.datagovernance.dto.TrackTypeEnum;
import avicit.form.datagovernance.dao.BusinessDomainDao;
import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import avicit.form.datagovernance.entity.BusinessDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 业务域 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现；
 * 同时通过注入旧的 {@link BusinessDomainDao} 实现业务域特有的
 * 树形结构、Map 参数增删改等业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class BusinessDomainServiceImpl
        extends BaseServiceImpl<BusinessDomainDao, BusinessDomain>
        implements IBusinessDomainService {

    private static final Logger log = LoggerFactory.getLogger(BusinessDomainServiceImpl.class);

    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    /**
     * 获取业务域树状结构
     */
    @Override
    public List<BusinessDomain> getDomainTree() {
        log.debug("获取业务域树");
        List<BusinessDomain> allDomains = baseMapper.findTree();
        return buildTree(allDomains);
    }

    /**
     * 获取业务域扁平列表
     */
    @Override
    @Cacheable("businessDomains")
    public List<BusinessDomain> getDomainList() {
        log.debug("获取业务域扁平列表");
        return baseMapper.findAll();
    }

    /**
     * 根据ID获取业务域详情
     */
    @Override
    public BusinessDomain getDomainById(Long id) {
        log.debug("获取业务域详情, id={}", id);
        BusinessDomain domain = baseMapper.findById(id);
        if (domain != null) {
            // 详情需返回直接子域列表，供前端「子域列表」Tab 渲染
            domain.setChildren(baseMapper.findByParentId(id));
        }
        return domain;
    }

    /**
     * 新增业务域
     */
    @Override
    @CacheEvict(value = "businessDomains", allEntries = true)
    public void addDomain(Map<String, Object> params) {
        log.info("新增业务域, domainCode={}, domainName={}", params.get("domainCode"), params.get("domainName"));
        baseMapper.insert(params);
    }

    /**
     * 新增业务域（DTO 入参重载）
     * <p>将 DTO 转 Map 后委托给 {@link #addDomain(Map)}，保留 owner 字段兼容内部读取。</p>
     * <p>V5.0：自动推导 nodeType 和 trackType，并校验父子类型约束。</p>
     */
    @Override
    @AuditLog(operationType = "INSERT", detail = "新增数据架构节点")
    @CacheEvict(value = "businessDomains", allEntries = true)
    public void addDomain(BusinessDomainCreateRequest request) {
        // 1. 根据 parentId 推导父节点类型
        NodeTypeEnum parentType = null;
        TrackTypeEnum parentTrack = null;
        if (request.getParentId() != null) {
            BusinessDomain parent = baseMapper.findById(request.getParentId());
            if (parent == null) {
                throw new IllegalArgumentException("父业务域不存在: " + request.getParentId());
            }
            parentType = NodeTypeEnum.fromCode(parent.getNodeType());
            parentTrack = TrackTypeEnum.fromCode(parent.getTrackType());
            if (parentType == null) {
                parentType = NodeTypeEnum.DOMAIN; // 兼容存量数据
            }
        }

        // 2. 校验：如果父节点是叶子节点，不允许建子节点
        if (parentType != null && parentType.isLeaf()) {
            throw new IllegalArgumentException(
                "节点 [" + parentType.getDisplayName() + "] 是叶子节点，不允许再创建子节点"
            );
        }

        // 3. 推导并校验 nodeType
        String nodeType = request.getNodeType();
        NodeTypeEnum[] allowedChildren = NodeTypeEnum.getAllowedChildren(parentType);
        if (nodeType == null || nodeType.isEmpty()) {
            // 未指定时自动推导：只有一个选项时自动选，有多个选项时抛异常要求指定
            if (allowedChildren.length == 1) {
                nodeType = allowedChildren[0].getCode();
            } else if (allowedChildren.length > 1) {
                String options = Arrays.stream(allowedChildren)
                    .map(e -> e.getCode() + "(" + e.getDisplayName() + ")")
                    .collect(Collectors.joining(", "));
                throw new IllegalArgumentException(
                    "当前父节点 [" + (parentType == null ? "根级" : parentType.getDisplayName())
                    + "] 下允许创建多种节点类型，请指定 nodeType，可选值: " + options
                );
            } else {
                throw new IllegalArgumentException("当前节点下不允许创建子节点");
            }
        } else {
            // 已指定时校验是否合法
            NodeTypeEnum targetType = NodeTypeEnum.fromCode(nodeType);
            if (targetType == null) {
                throw new IllegalArgumentException("无效的节点类型: " + nodeType);
            }
            boolean allowed = false;
            for (NodeTypeEnum e : allowedChildren) {
                if (e == targetType) { allowed = true; break; }
            }
            if (!allowed) {
                String options = Arrays.stream(allowedChildren)
                    .map(e -> e.getCode() + "(" + e.getDisplayName() + ")")
                    .collect(Collectors.joining(", "));
                throw new IllegalArgumentException(
                    "节点类型 [" + targetType.getDisplayName() + "] 不允许挂在 ["
                    + (parentType == null ? "根级" : parentType.getDisplayName()) + "] 下，可选值: "
                    + (options.isEmpty() ? "无" : options)
                );
            }
        }

        // 4. 推导 trackType
        String trackType = request.getTrackType();
        NodeTypeEnum finalNodeType = NodeTypeEnum.fromCode(nodeType);
        if (trackType == null || trackType.isEmpty()) {
            if (finalNodeType == NodeTypeEnum.DOMAIN) {
                trackType = TrackTypeEnum.UNDEFINED.getCode();
            } else if (parentTrack != null) {
                trackType = parentTrack.getCode();
            } else {
                // 根据 nodeType 推导
                if (finalNodeType == NodeTypeEnum.FLOW_GROUP || finalNodeType == NodeTypeEnum.FLOW) {
                    trackType = TrackTypeEnum.PROCESS.getCode();
                } else {
                    trackType = TrackTypeEnum.SUBJECT.getCode();
                }
            }
        }

        Map<String, Object> params = new HashMap<>();
        params.put("domainCode", request.getDomainCode());
        params.put("domainName", request.getDomainName());
        params.put("description", request.getDescription());
        params.put("parentId", request.getParentId());
        params.put("ownerUser", request.getOwnerUser());
        params.put("owner", request.getOwnerUser()); // 兼容 Service 内部可能的 owner 字段读取
        params.put("sortOrder", request.getSortOrder());
        params.put("nodeType", nodeType);
        params.put("trackType", trackType);
        // V5.7 权责划分（业务 / IT / 数据）
        params.put("bizOwnerDept", request.getBizOwnerDept());
        params.put("bizOwnerLeader", request.getBizOwnerLeader());
        params.put("bizOwnerUser", request.getBizOwnerUser());
        params.put("itOwnerDept", request.getItOwnerDept());
        params.put("itOwnerLeader", request.getItOwnerLeader());
        params.put("itOwnerUser", request.getItOwnerUser());
        params.put("dataOwnerDept", request.getDataOwnerDept());
        params.put("dataOwnerLeader", request.getDataOwnerLeader());
        addDomain(params);
    }

    /**
     * 修改业务域
     */
    @Override
    @CacheEvict(value = "businessDomains", allEntries = true)
    public void updateDomain(Map<String, Object> params) {
        log.info("修改业务域, id={}", params.get("id"));
        baseMapper.update(params);
    }

    /**
     * 修改业务域（DTO 入参重载）
     * <p>将 path id 与 DTO 字段合并为 Map 后委托给 {@link #updateDomain(Map)}，保留 owner 字段兼容内部读取。</p>
     * <p>V5.0：支持修改 nodeType 和 trackType（修改时不强制校验层级约束，但给出警告）。</p>
     */
    @Override
    @AuditLog(operationType = "UPDATE", detail = "修改数据架构节点")
    @CacheEvict(value = "businessDomains", allEntries = true)
    public void updateDomain(Long id, BusinessDomainUpdateRequest request) {
        // 如果修改了 nodeType，做基本合法性校验
        if (request.getNodeType() != null && !request.getNodeType().isEmpty()) {
            NodeTypeEnum targetType = NodeTypeEnum.fromCode(request.getNodeType());
            if (targetType == null) {
                throw new IllegalArgumentException("无效的节点类型: " + request.getNodeType());
            }
        }
        // 如果修改了 trackType，做基本合法性校验
        if (request.getTrackType() != null && !request.getTrackType().isEmpty()) {
            TrackTypeEnum targetTrack = TrackTypeEnum.fromCode(request.getTrackType());
            if (targetTrack == null) {
                throw new IllegalArgumentException("无效的轨道类型: " + request.getTrackType());
            }
        }

        // parentId 兜底（2026-11-17 修复「编辑子架构后跳到根层级」）：
        // 下游 update SQL 对 PARENT_ID 是全量赋值（PARENT_ID = #{parentId}），
        // 前端编辑弹窗此前未回传 parentId（handleEditChild 里把它置成了 null），
        // 结果子节点被静默打成根节点。这里在未显式传值时沿用库中原父。
        // 若确需把节点移到根，应显式传 0 而非 null（0 视为「置为根」）。
        Long parentId = request.getParentId();
        if (parentId == null && id != null) {
            BusinessDomain current = baseMapper.findById(id);
            if (current != null) {
                parentId = current.getParentId();
            }
        }

        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("domainCode", request.getDomainCode());
        params.put("domainName", request.getDomainName());
        params.put("description", request.getDescription());
        params.put("parentId", parentId);
        params.put("ownerUser", request.getOwnerUser());
        params.put("owner", request.getOwnerUser()); // 兼容 Service 内部可能的 owner 字段读取
        params.put("sortOrder", request.getSortOrder());
        params.put("nodeType", request.getNodeType());
        params.put("trackType", request.getTrackType());
        // V5.7 权责划分（业务 / IT / 数据）
        params.put("bizOwnerDept", request.getBizOwnerDept());
        params.put("bizOwnerLeader", request.getBizOwnerLeader());
        params.put("bizOwnerUser", request.getBizOwnerUser());
        params.put("itOwnerDept", request.getItOwnerDept());
        params.put("itOwnerLeader", request.getItOwnerLeader());
        params.put("itOwnerUser", request.getItOwnerUser());
        params.put("dataOwnerDept", request.getDataOwnerDept());
        params.put("dataOwnerLeader", request.getDataOwnerLeader());
        updateDomain(params);
    }

    /**
     * 删除业务域
     *
     * <p>校验：存在子节点或关联表时不允许删除</p>
     */
    @Override
    @AuditLog(operationType = "DELETE", detail = "删除数据架构节点")
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "businessDomains", allEntries = true)
    public boolean deleteDomain(Long id) {
        log.info("删除业务域, id={}", id);
        List<BusinessDomain> children = baseMapper.findByParentId(id);
        if (children != null && !children.isEmpty()) {
            log.warn("业务域 {} 存在子节点，无法删除", id);
            return false;
        }
        List<Map<String, Object>> tables = EntityConvertUtil.toMapList(tableBusinessMetaDao.findByDomainId(id));
        if (tables != null && !tables.isEmpty()) {
            log.warn("业务域 {} 存在关联表，无法删除", id);
            return false;
        }
        baseMapper.delete(id);
        return true;
    }

    /**
     * 构建业务域树状结构
     */
    private List<BusinessDomain> buildTree(List<BusinessDomain> domainList) {
        List<BusinessDomain> roots = new ArrayList<>();
        Map<Long, BusinessDomain> nodeMap = new HashMap<>();

        // 第一遍：构建节点Map，初始化children列表
        for (BusinessDomain domain : domainList) {
            nodeMap.put(domain.getId(), domain);
            domain.setChildren(new ArrayList<>());
        }

        // 第二遍：构建父子关系
        for (BusinessDomain domain : domainList) {
            Long parentId = domain.getParentId();
            if (parentId == null) {
                roots.add(domain);
            } else {
                BusinessDomain parent = nodeMap.get(parentId);
                if (parent != null) {
                    parent.getChildren().add(domain);
                } else {
                    roots.add(domain);
                }
            }
        }
        return roots;
    }
}
