package avicit.form.resultshare.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ResultRecord 自定义查询入口（XML namespace 指向本接口）。
 * <p>业务层请注入本 Dao，而不是 ResultRecordMapper —— 语句绑定在 Dao 的命名空间上。</p>
 */
public interface ResultRecordDao extends ResultRecordMapper {

    /**
     * 按「成果类型 + 外部主键集合」取目标记录主键（同步写入后回定位用）。
     *
     * @param categoryId  成果类型
     * @param externalIds 外部主键集合（非空）
     * @return 主键列表（可能为空）
     */
    List<Long> selectIdsByExternalIds(@Param("categoryId") Long categoryId,
                                      @Param("externalIds") List<String> externalIds);

    /**
     * 仅更新检索聚合列（同步收尾时用 Java 重算，避免把人工补填字段的值抹掉）。
     *
     * @param id         记录主键
     * @param searchText 检索聚合文本
     * @param tagsText   标签聚合文本
     * @return 影响行数
     */
    int updateSearchText(@Param("id") Long id,
                         @Param("searchText") String searchText,
                         @Param("tagsText") String tagsText);

    /**
     * 成果概览「最近更新」：按更新时间倒序取前 N 条（实时查询，不进快照）。
     *
     * @param status 记录状态过滤；null = 不过滤（管理视角）
     * @param limit  条数
     * @return 最近更新条目
     */
    List<avicit.form.resultshare.dto.ResultCockpitRecentItem> selectRecentForCockpit(
            @Param("status") String status, @Param("limit") int limit);

    /**
     * 变更成果状态（发布 / 下架 / 转草稿），同时维护 {@code PUBLISH_TIME}。
     *
     * <p>发布：首次发布落 SYSDATE，重复发布保留首次发布时间；
     * 转草稿：清空发布时间；下架：保留发布时间。</p>
     *
     * @param id       记录主键
     * @param status   目标状态
     * @param operator 操作人
     * @return 影响行数（已软删的记录不会被更新）
     */
    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("operator") String operator);

    /**
     * 开放接口：统计可对外成果数（仅已发布、未删除）。
     *
     * @param categoryIds 类型子树主键；null 或空 = 全部类型
     * @return 行数
     */
    long countOpenItems(@Param("categoryIds") List<Long> categoryIds);

    /**
     * 开放接口：全量取成果清单（四列扁平结构）。
     *
     * <p>不走 {@code pageDynamic} 的内存过滤，由数据库一次取回。</p>
     *
     * @param categoryIds 类型子树主键；null 或空 = 全部类型
     * @return 清单行
     */
    List<avicit.form.resultshare.dto.OpenResultItem> selectOpenItems(
            @Param("categoryIds") List<Long> categoryIds);

    /**
     * 全量对账：取某类型下所有同步来源（EXTERNAL_ID 非空）且未删除的外部主键。
     *
     * @param categoryId 成果类型
     * @return 外部主键列表
     */
    List<String> selectSyncExternalIds(@Param("categoryId") Long categoryId);

    /**
     * 全量对账：把源端已不存在的同步记录置入回收站（软删，可恢复）。
     *
     * @param categoryId  成果类型
     * @param externalIds 待软删的外部主键（非空）
     * @return 影响行数
     */
    int markDeletedByExternalIds(@Param("categoryId") Long categoryId,
                                 @Param("externalIds") List<String> externalIds);
}
