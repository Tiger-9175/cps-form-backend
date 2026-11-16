package avicit.form.resultshare.dao;

import avicit.form.resultshare.entity.ResultFieldDef;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ResultFieldDef 自定义查询入口（XML namespace 指向本接口）。
 * <p>业务层请注入本 Dao，而不是 ResultFieldDefMapper —— 语句绑定在 Dao 的命名空间上。</p>
 */
public interface ResultFieldDefDao extends ResultFieldDefMapper {

    /**
     * 按成果类型取全部字段定义（含停用），按 SORT_NO 升序。
     *
     * @param categoryId 成果类型主键
     * @return 字段定义列表（可能为空）
     */
    List<ResultFieldDef> selectByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 批量标记为「数据同步维护」字段（加锁）。
     *
     * @param configId   同步配置主键
     * @param categoryId 成果类型主键（限定范围，防止 fieldKey 跨类型误伤）
     * @param fieldKeys  字段键集合（非空）
     * @return 影响行数
     */
    int updateSyncFlag(@Param("configId") Long configId,
                       @Param("categoryId") Long categoryId,
                       @Param("fieldKeys") List<String> fieldKeys);

    /**
     * 批量解除「数据同步维护」标记（解锁，历史值保留）。
     *
     * @param categoryId 成果类型主键
     * @param fieldKeys  字段键集合（非空）
     * @return 影响行数
     */
    int clearSyncFlag(@Param("categoryId") Long categoryId,
                      @Param("fieldKeys") List<String> fieldKeys);

    /**
     * 按配置批量解锁（删除整条同步配置时使用）。
     *
     * @param configId 同步配置主键
     * @return 影响行数
     */
    int clearSyncFlagByConfigId(@Param("configId") Long configId);
}
