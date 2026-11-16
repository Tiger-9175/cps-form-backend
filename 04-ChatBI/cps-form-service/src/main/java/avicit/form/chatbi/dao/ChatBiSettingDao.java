package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiSetting;
import com.baomidou.dynamic.datasource.annotation.DS;

import java.util.List;

/** 运行时设置 DAO。 */
@DS("lcqd")
public interface ChatBiSettingDao {

    List<ChatBiSetting> findAll();

    int upsert(ChatBiSetting setting);
}
