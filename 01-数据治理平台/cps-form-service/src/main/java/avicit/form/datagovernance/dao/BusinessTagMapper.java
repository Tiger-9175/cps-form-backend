package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.BusinessTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 业务标签 Mapper 接口
 *
 * <p>继承 {@link BaseMapper}，自动获得通用 CRUD 方法（insert/updateById/deleteById/
 * selectById/selectList/selectPage/selectCount），无需在 XML 中重复声明方法签名。
 * 本接口仅声明模块自定义查询方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
@Mapper
public interface BusinessTagMapper extends BaseMapper<BusinessTag> {

    /**
     * 按条件查询业务标签（支持 tagType 和 keyword 可选过滤）
     *
     * <p>两个参数均为可选：tagType 精确匹配标签类型，keyword 模糊匹配标签名称或编码。
     * 当两者都为空时等价于全量查询（按排序号升序）。</p>
     *
     * @param tagType 标签类型（可为 null）
     * @param keyword 关键字（可为 null，模糊匹配 tagName / tagCode）
     * @return 匹配的业务标签列表
     */
    List<BusinessTag> findByCondition(@Param("tagType") String tagType, @Param("keyword") String keyword);

    /**
     * 按标签编码精确查询
     *
     * @param tagCode 标签编码
     * @return 业务标签对象，不存在时返回 null
     */
    BusinessTag findByCode(@Param("tagCode") String tagCode);
}
