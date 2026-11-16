package avicit.form.resultshare.service;

import avicit.form.resultshare.common.OpenApiException;
import avicit.form.resultshare.config.OpenApiProperties;
import avicit.form.resultshare.dao.ResultCategoryDao;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.dto.OpenResultItem;
import avicit.form.resultshare.dto.OpenResultList;
import avicit.form.resultshare.entity.ResultCategory;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 开放接口 —— 成果清单查询。
 *
 * <p>对外只暴露四列（类型编码 / 类型名称 / 成果编号 / 成果名称），
 * 且只看「已发布 + 未删除」，草稿与下架一律不对外。</p>
 *
 * <p>调用方按需一次性拉全量（不是分页浏览），因此这里不分页；
 * 用 {@code max-rows} 兜住内存，超限明确报错而不是静默截断——
 * 静默截断会让对方以为"数据就这么多"。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Service
@DS("lcqd")
public class OpenResultQueryService {

    private static final String STATUS_ENABLED = "ENABLED";

    @Autowired
    private OpenApiProperties properties;

    @Autowired
    private ResultRecordDao recordDao;

    @Autowired
    private ResultCategoryDao categoryDao;

    @Autowired
    private IResultCategoryService categoryService;

    /**
     * 查询成果清单。
     *
     * @param appKey       调用方应用标识（由鉴权过滤器写入）
     * @param categoryCode 成果类型编码；为空表示全部类型
     * @return 清单
     */
    @Transactional(readOnly = true)
    public OpenResultList query(String appKey, String categoryCode) {
        OpenApiProperties.App app = properties.find(appKey);
        if (app == null) {
            throw new OpenApiException("40001", 401, "AppKey 无效");
        }

        String code = trimToNull(categoryCode);
        List<Long> categoryIds = null;

        if (code != null) {
            if (!app.canAccess(code)) {
                throw new OpenApiException("40301", 403, "该应用无权访问成果类型: " + code);
            }
            ResultCategory category = categoryDao.selectByCode(code);
            if (category == null) {
                throw new OpenApiException("40401", 404, "成果类型不存在: " + code);
            }
            if (!STATUS_ENABLED.equalsIgnoreCase(category.getStatus())) {
                throw new OpenApiException("40401", 404, "成果类型已停用: " + code);
            }
            // 传父节点时按子树取，与内部列表口径一致
            List<Long> subtree = categoryService.subtreeIds(category.getId());
            categoryIds = subtree == null ? new ArrayList<Long>() : new ArrayList<Long>(subtree);
        }

        OpenResultList result = new OpenResultList();
        result.setCategoryCode(code);
        result.setGeneratedAt(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));

        if (categoryIds != null && categoryIds.isEmpty()) {
            result.setTotal(0L);
            return result;
        }

        long total = recordDao.countOpenItems(categoryIds);
        if (total > properties.getMaxRows()) {
            throw new OpenApiException("40003", 400,
                    "数据量 " + total + " 行超过单次上限 " + properties.getMaxRows()
                            + " 行，请按成果类型分批获取");
        }

        List<OpenResultItem> rows = recordDao.selectOpenItems(categoryIds);
        result.setRows(rows == null ? new ArrayList<OpenResultItem>() : rows);
        result.setTotal(total);
        return result;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
