package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiSemApi;
import com.baomidou.dynamic.datasource.annotation.DS;

import java.util.List;

/** 指标平台 API 目录 DAO。 */
@DS("lcqd")
public interface ChatBiSemApiDao {

    List<ChatBiSemApi> findAll();

    int count();
}
