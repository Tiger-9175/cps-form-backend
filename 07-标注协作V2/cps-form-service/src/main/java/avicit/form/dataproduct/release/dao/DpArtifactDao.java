package avicit.form.dataproduct.release.dao;

import avicit.form.dataproduct.release.domain.DpArtifact;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 统一产物制品 DAO（XML: release/dao/DpArtifactMapper.xml）。 */
public interface DpArtifactDao {

    List<DpArtifact> selectArtifacts(@Param("bizType") String bizType,
                                     @Param("bizId") Long bizId);

    DpArtifact selectArtifactById(@Param("id") Long id);

    int insertArtifact(DpArtifact artifact);

    int deleteArtifacts(@Param("bizType") String bizType,
                        @Param("bizId") Long bizId);

    int deleteArtifactsByType(@Param("bizType") String bizType,
                              @Param("bizId") Long bizId,
                              @Param("artifactType") String artifactType);
}
