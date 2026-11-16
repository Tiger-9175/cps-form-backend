package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.TableFavoriteDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 用户表收藏服务
 * 管理用户对数据表的收藏操作：添加、取消、列表查询、状态检查
 *
 * @since V3.2.0
 */
@Service
@DS("lcqd")
public class TableFavoriteService {

    @Autowired
    private TableFavoriteDao tableFavoriteDao;

    /**
     * 添加收藏（幂等：已收藏直接返回成功）
     */
    @Transactional(rollbackFor = Exception.class)
    public void addFavorite(String userName, String tableName) {
        if (tableFavoriteDao.existsByUserAndTable(userName, tableName) > 0) {
            return; // 已收藏，幂等返回
        }
        Map<String, Object> params = new HashMap<>();
        params.put("userName", userName);
        params.put("tableName", tableName);
        tableFavoriteDao.insert(params);
    }

    /**
     * 取消收藏
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeFavorite(String userName, String tableName) {
        tableFavoriteDao.deleteByUserAndTable(userName, tableName);
    }

    /**
     * 查询用户的所有收藏列表
     */
    public List<Map<String, Object>> listFavorites(String userName) {
        return tableFavoriteDao.findFavoritesByUser(userName);
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorited(String userName, String tableName) {
        return tableFavoriteDao.existsByUserAndTable(userName, tableName) > 0;
    }

    /**
     * 查询某表被收藏的总次数
     */
    public int getFavoriteCount(String tableName) {
        return tableFavoriteDao.countByTableName(tableName);
    }
}
