package avicit.form.resultshare.dao;

import avicit.form.resultshare.entity.ResultCategory;
import org.apache.ibatis.annotations.Param;

/**
 * ResultCategory 自定义查询入口（XML namespace 指向本接口）。
 * <p>业务层请注入本 Dao，而不是 ResultCategoryMapper —— 语句绑定在 Dao 的命名空间上。</p>
 */
public interface ResultCategoryDao extends ResultCategoryMapper {

    /**
     * 按类型编码取类型（开放接口用编码而非内部主键对外）。
     *
     * @param code 类型编码
     * @return 类型；不存在返回 null
     */
    ResultCategory selectByCode(@Param("code") String code);
}
