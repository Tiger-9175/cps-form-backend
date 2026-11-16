package avicit.form.resultshare.dao;

import avicit.form.resultshare.entity.ResultStatSnapshot;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ResultStatSnapshot 自定义查询入口（XML namespace 指向本接口）。
 *
 * <p>8 个 {@code insertBlock*} 方法各自是一条 {@code INSERT ... SELECT} 聚合语句，
 * 源只扫一次、结果直接落快照表，不在 Java 侧搬运行。参数约定统一为三件套：</p>
 * <ul>
 *   <li>{@code snapshotNo} 批次号</li>
 *   <li>{@code perspective} BUSINESS / ADMIN</li>
 *   <li>{@code status} 记录状态过滤：BUSINESS 传 {@code PUBLISHED}，ADMIN 传 {@code null}（不过滤）</li>
 * </ul>
 */
public interface ResultStatSnapshotDao extends ResultStatSnapshotMapper {

    /**
     * 取某视角最新批次号。
     *
     * @param perspective 视角
     * @return 批次号；无数据返回 null
     */
    String selectLatestSnapshotNo(@Param("perspective") String perspective);

    /**
     * 取某批次全部快照行。
     *
     * @param perspective 视角
     * @param snapshotNo  批次号
     * @return 快照行（按区块、排序号、维度键升序）
     */
    List<ResultStatSnapshot> selectBySnapshot(@Param("perspective") String perspective,
                                              @Param("snapshotNo") String snapshotNo);

    /**
     * 只保留最近 N 批，其余删除。
     *
     * @param keep 保留批次数
     * @return 删除行数
     */
    int deleteOlderThan(@Param("keep") int keep);

    /** 区块 KPI：总量 / 本年新增 / 覆盖类型 / 覆盖单位 / 附件数 / 待发布 / 待完善 */
    int insertBlockKpi(@Param("snapshotNo") String snapshotNo,
                       @Param("perspective") String perspective,
                       @Param("status") String status);

    /** 区块 DIST_CATEGORY：末级分类 + 有直属数据的父分类 */
    int insertBlockCategory(@Param("snapshotNo") String snapshotNo,
                            @Param("perspective") String perspective,
                            @Param("status") String status);

    /** 区块 DIST_YEAR：按生效时间年度分组 */
    int insertBlockYear(@Param("snapshotNo") String snapshotNo,
                        @Param("perspective") String perspective,
                        @Param("status") String status);

    /** 区块 DIST_ORG：主承单位 Top 20 */
    int insertBlockOrg(@Param("snapshotNo") String snapshotNo,
                       @Param("perspective") String perspective,
                       @Param("status") String status);

    /** 区块 DIST_OWNER：负责人 Top 20 */
    int insertBlockOwner(@Param("snapshotNo") String snapshotNo,
                         @Param("perspective") String perspective,
                         @Param("status") String status);

    /** 区块 TREND：近 24 个月新增数 + 累计值 */
    int insertBlockTrend(@Param("snapshotNo") String snapshotNo,
                         @Param("perspective") String perspective,
                         @Param("status") String status);

    /** 区块 QUALITY：5 个关键字段的填充数 */
    int insertBlockQuality(@Param("snapshotNo") String snapshotNo,
                           @Param("perspective") String perspective,
                           @Param("status") String status);

    /** 区块 SOURCE_MIX：人工录入 / 数据采集构成 */
    int insertBlockSourceMix(@Param("snapshotNo") String snapshotNo,
                             @Param("perspective") String perspective,
                             @Param("status") String status);
}
