package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.BusinessTag;

import java.util.List;

/**
 * 业务标签 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约
 * （save/updateById/removeById/getById/list/page），
 * 本接口仅声明模块自定义业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public interface IBusinessTagService extends IService<BusinessTag> {

    /**
     * 按条件查询业务标签（支持 tagType 和 keyword 可选过滤）
     *
     * @param tagType 标签类型（可为 null）
     * @param keyword 关键字（可为 null，模糊匹配 tagName / tagCode）
     * @return 匹配的业务标签列表
     */
    List<BusinessTag> findByCondition(String tagType, String keyword);
}
