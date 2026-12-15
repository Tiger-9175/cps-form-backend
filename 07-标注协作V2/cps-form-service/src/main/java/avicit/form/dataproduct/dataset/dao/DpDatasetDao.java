package avicit.form.dataproduct.dataset.dao;

import avicit.form.dataproduct.dataset.domain.DpDataset;
import avicit.form.dataproduct.dataset.domain.DpDatasetVersion;
import avicit.form.dataproduct.dataset.domain.DpDatasetVersionItem;
import avicit.form.dataproduct.dataset.domain.DpItem;
import avicit.form.dataproduct.dataset.domain.DpItemVersion;
import avicit.form.dataproduct.dataset.dto.DpVersionItemView;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 数据集 / 版本 / 样本 DAO（XML: dataset/dao/DpDatasetMapper.xml）。 */
public interface DpDatasetDao {

    List<DpDataset> selectDatasetPage(@Param("keyword") String keyword,
                                      @Param("dataType") String dataType,
                                      @Param("status") String status,
                                      @Param("offset") int offset,
                                      @Param("pageSize") int pageSize);

    long countDataset(@Param("keyword") String keyword,
                      @Param("dataType") String dataType,
                      @Param("status") String status);

    DpDataset selectDatasetById(@Param("id") Long id);

    int countDatasetCode(@Param("code") String code, @Param("excludeId") Long excludeId);

    int insertDataset(DpDataset dataset);

    int updateDataset(DpDataset dataset);

    int updateDatasetCurrentVersion(@Param("datasetId") Long datasetId,
                                    @Param("versionId") Long versionId,
                                    @Param("operator") String operator);

    Integer selectMaxVersionNo(@Param("datasetId") Long datasetId);

    int insertVersion(DpDatasetVersion version);

    DpDatasetVersion selectVersionById(@Param("id") Long id);

    List<DpDatasetVersion> selectVersions(@Param("datasetId") Long datasetId);

    int freezeVersion(@Param("id") Long id, @Param("operator") String operator);

    int updateVersionHash(@Param("id") Long id, @Param("contentHash") String contentHash);

    int insertVersionItem(DpDatasetVersionItem item);

    long countVersionItems(@Param("versionId") Long versionId);

    List<DpVersionItemView> selectVersionItemsPage(@Param("versionId") Long versionId,
                                                   @Param("offset") int offset,
                                                   @Param("pageSize") int pageSize);

    List<DpVersionItemView> selectVersionItems(@Param("versionId") Long versionId);

    int insertItem(DpItem item);

    int updateItemCurrentVersion(@Param("itemId") Long itemId,
                                 @Param("versionId") Long versionId,
                                 @Param("operator") String operator);

    DpItem selectItemById(@Param("itemId") Long itemId);

    List<DpItem> selectActiveItems(@Param("datasetId") Long datasetId);

    List<DpItem> selectItemsByIds(@Param("ids") List<Long> ids);

    int updateItemStatus(@Param("itemId") Long itemId,
                         @Param("status") String status,
                         @Param("operator") String operator);

    long countVersionRefs(@Param("itemId") Long itemId);

    int insertItemVersion(DpItemVersion version);

    DpItemVersion selectItemVersionById(@Param("id") Long id);

    long countItems(@Param("datasetId") Long datasetId, @Param("keyword") String keyword);

    List<DpVersionItemView> selectItemsPage(@Param("datasetId") Long datasetId,
                                            @Param("keyword") String keyword,
                                            @Param("offset") int offset,
                                            @Param("pageSize") int pageSize);
}
