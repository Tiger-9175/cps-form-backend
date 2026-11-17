package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiSourceContract;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 数据源契约 DAO。 */
@DS("lcqd")
public interface ChatBiSourceContractDao {

    List<ChatBiSourceContract> findAll(@Param("sourceType") String sourceType);

    ChatBiSourceContract findById(@Param("id") Long id);

    ChatBiSourceContract findByRef(@Param("sourceType") String sourceType,
                                   @Param("sourceRef") String sourceRef);

    int insert(ChatBiSourceContract contract);

    int update(ChatBiSourceContract contract);

    int delete(@Param("id") Long id);
}
