package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ModelDesign;
import avicit.form.datagovernance.entity.ModelField;
import avicit.form.datagovernance.entity.ModelTable;
import avicit.form.datagovernance.entity.ModelVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据建模平台数据访问接口
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
@Mapper
public interface ModelDesignDao {

    // ====== 模型 CRUD ======

    List<ModelDesign> findAll(@Param("keyword") String keyword,
                              @Param("layerCode") String layerCode,
                              @Param("status") String status);

    ModelDesign findById(@Param("id") Long id);

    int countByName(@Param("modelName") String modelName);

    void insert(ModelDesign model);

    void update(ModelDesign model);

    void updateStatus(@Param("id") Long id, @Param("status") String status);

    void delete(@Param("id") Long id);

    // ====== 模型表 CRUD ======

    List<ModelTable> findTablesByModelId(@Param("modelId") Long modelId);

    ModelTable findTableById(@Param("tableId") Long tableId);

    void insertTable(ModelTable table);

    void updateTable(ModelTable table);

    void deleteTable(@Param("tableId") Long tableId);

    void deleteTablesByModelId(@Param("modelId") Long modelId);

    // ====== 模型字段 CRUD ======

    List<ModelField> findFieldsByTableId(@Param("tableId") Long tableId);

    void insertField(ModelField field);

    void updateField(ModelField field);

    void deleteField(@Param("fieldId") Long fieldId);

    void deleteFieldsByTableId(@Param("tableId") Long tableId);

    // ====== 版本管理 ======

    Integer getMaxVersion(@Param("modelId") Long modelId);

    void insertVersion(ModelVersion version);

    List<ModelVersion> findVersionsByModelId(@Param("modelId") Long modelId);

    ModelVersion findVersionById(@Param("versionId") Long versionId);

    ModelVersion findVersionByModelIdAndNo(@Param("modelId") Long modelId,
                                           @Param("versionNo") Integer versionNo);
}
