package avicit.form.resultshare.dao;


import avicit.form.resultshare.common.base.BaseMapper;
import avicit.form.resultshare.entity.ResultFieldValue;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ResultFieldValue 基础 CRUD 契约（对应 XML 中同名的 7 个语句）。
 */
public interface ResultFieldValueMapper extends BaseMapper<ResultFieldValue> {

    /**
     * 按成果主键集合批量查询字段值（供列表页一次性回填，避免 N+1）。
     *
     * <p>调用方须保证 {@code resultIds} 非空；空集合请勿调用（{@code IN ()} 非法）。</p>
     *
     * @param resultIds 成果主键列表
     * @return 字段值列表（按 resultId、fieldKey、sortNo 排序）
     */
    List<ResultFieldValue> selectByResultIds(@Param("resultIds") List<Long> resultIds);
}
