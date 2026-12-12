package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnDataset;
import avicit.form.annotation.entity.AnDatasetItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 数据集与样本 DAO（XML: dao/DatasetMapper.xml）。 */
public interface DatasetDao {

    List<AnDataset> selectPage(@Param("keyword") String keyword,
                               @Param("dataType") String dataType,
                               @Param("status") String status,
                               @Param("offset") int offset,
                               @Param("pageSize") int pageSize);

    long selectCount(@Param("keyword") String keyword,
                     @Param("dataType") String dataType,
                     @Param("status") String status);

    List<AnDataset> selectList(@Param("dataType") String dataType);

    AnDataset selectById(@Param("id") Long id);

    int insert(AnDataset dataset);

    int update(AnDataset dataset);

    int deleteById(@Param("id") Long id);

    int deleteItemsByDataset(@Param("datasetId") Long datasetId);

    int countByCode(@Param("code") String code, @Param("excludeId") Long excludeId);

    int countTaskRefs(@Param("datasetId") Long datasetId);

    /** 按样本表重算 ITEM_TOTAL（增删样本后调用） */
    int refreshItemTotal(@Param("datasetId") Long datasetId);

    /** 样本变更后递增数据集版本，任务/发布物据此记录快照版本 */
    int bumpVersion(@Param("datasetId") Long datasetId);

    List<AnDatasetItem> selectItemsPage(@Param("datasetId") Long datasetId,
                                        @Param("keyword") String keyword,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);

    long selectItemsCount(@Param("datasetId") Long datasetId,
                          @Param("keyword") String keyword);

    List<AnDatasetItem> selectItemsByDataset(@Param("datasetId") Long datasetId);

    List<AnDatasetItem> selectItemsByIds(@Param("ids") List<Long> ids);

    AnDatasetItem selectItemById(@Param("itemId") Long itemId);

    Integer selectMaxItemNo(@Param("datasetId") Long datasetId);

    int insertItem(AnDatasetItem item);

    int deleteItem(@Param("itemId") Long itemId);

    int countItemRefs(@Param("itemId") Long itemId);
}
