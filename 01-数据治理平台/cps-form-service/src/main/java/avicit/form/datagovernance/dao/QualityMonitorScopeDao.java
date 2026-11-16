package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.QualityMonitorScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 质量监控范围-受控库清单数据访问接口
 *
 * <p>管理纳入质量监控的库（schema）/数据源清单。清单是各 Mapper 中
 * owner 过滤条件的唯一取值来源，因此新增库无需修改 SQL。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@Mapper
public interface QualityMonitorScopeDao {

    /**
     * 查询受控清单（可按状态筛选）。
     *
     * @param status 状态筛选，为空表示全部
     * @return 清单列表
     */
    List<QualityMonitorScope> findScopes(@Param("status") String status);

    /**
     * 按主键查询清单项。
     *
     * @param id 主键
     * @return 清单项，不存在时返回 null
     */
    QualityMonitorScope findById(@Param("id") Long id);

    /**
     * 发现候选：当前库中存在、但尚未登记到受控清单的业务 schema。
     *
     * <p>判定依据为 {@code ALL_USERS.ORACLE_MAINTAINED = 'N'}（Oracle 12c+ 官方标记），
     * 用于自动排除系统 schema；兼容低版本时以 NVL 兜底。</p>
     *
     * @return 候选列表：scopeName / tableCnt
     */
    List<Map<String, Object>> findCandidates();

    /**
     * 查询已启用（ENABLED）的 owner 清单，供 SQL 过滤条件使用。
     *
     * @return owner 名称列表
     */
    List<String> findEnabledScopeNames();

    /**
     * 新增清单项（ID 由序列生成并回写）。
     *
     * @param scope 清单项
     * @return 影响行数
     */
    int insertScope(QualityMonitorScope scope);

    /**
     * 更新清单项的状态与启用标记。
     *
     * @param id          主键
     * @param status      目标状态
     * @param enabled     是否启用
     * @param confirmedBy 操作人
     * @param remark      备注
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("enabled") Integer enabled,
                     @Param("confirmedBy") String confirmedBy,
                     @Param("remark") String remark);

    /**
     * 刷新清单项的对象数。
     *
     * @param id       主键
     * @param tableCnt 最新对象数
     * @return 影响行数
     */
    int updateTableCnt(@Param("id") Long id, @Param("tableCnt") Integer tableCnt);

    /**
     * 统计当前库中指定 schema 的对象数。
     *
     * @param owner schema 名称
     * @return 对象数
     */
    int countTablesByOwner(@Param("owner") String owner);
}
