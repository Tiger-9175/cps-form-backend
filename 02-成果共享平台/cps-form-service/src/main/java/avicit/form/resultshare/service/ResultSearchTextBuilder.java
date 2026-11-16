package avicit.form.resultshare.service;

import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.entity.ResultFieldDef;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 冗余聚合文本构建器。
 *
 * <p>为免去检索时的跨 EAV join，{@code RESULT_RECORD} 冗余两列：</p>
 * <ul>
 *   <li>{@code SEARCH_TEXT} —— 所有 {@code is_searchable=1}（且启用、非附件）字段的值拼接；</li>
 *   <li>{@code TAGS_TEXT} —— {@code TAGS} 类型字段的值拼接。</li>
 * </ul>
 *
 * <p>纯函数组件，无状态，便于单测与复用（保存成果时调用）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Component
public class ResultSearchTextBuilder {

    /** 多值 / 段间分隔符（空格，与全局 LIKE 检索约定一致） */
    private static final String SEPARATOR = " ";

    /**
     * 构建 SEARCH_TEXT：拼接所有"可检索、启用、非附件"字段的文本值。
     *
     * @param defs   字段定义列表（可为 null）
     * @param values 字段值：key = fieldKey，单值 String / 多值 List
     * @return 拼接文本；无内容时返回空串
     */
    public String buildSearchText(List<ResultFieldDef> defs, Map<String, Object> values) {
        if (defs == null || defs.isEmpty() || values == null || values.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (ResultFieldDef def : defs) {
            if (def == null || def.getFieldKey() == null) {
                continue;
            }
            if (!"1".equals(def.getIsSearchable())) {
                continue;
            }
            if (!isEnabled(def)) {
                continue;
            }
            if (FieldTypeEnum.isValid(def.getFieldType())
                    && FieldTypeEnum.of(def.getFieldType()).isAttachment()) {
                continue;
            }
            appendValue(sb, values.get(def.getFieldKey()));
        }
        return sb.toString().trim();
    }

    /**
     * 构建 TAGS_TEXT：拼接所有 {@code TAGS} 类型字段的值。
     *
     * @param defs   字段定义列表（可为 null）
     * @param values 字段值
     * @return 拼接文本；无内容时返回空串
     */
    public String buildTagsText(List<ResultFieldDef> defs, Map<String, Object> values) {
        if (defs == null || defs.isEmpty() || values == null || values.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (ResultFieldDef def : defs) {
            if (def == null || def.getFieldKey() == null) {
                continue;
            }
            if (!FieldTypeEnum.TAGS.getCode().equalsIgnoreCase(def.getFieldType())) {
                continue;
            }
            appendValue(sb, values.get(def.getFieldKey()));
        }
        return sb.toString().trim();
    }

    /**
     * 将单个字段值（标量或集合）追加到缓冲区（段内以空格分隔）。
     *
     * @param sb    目标缓冲
     * @param value 单值 / 集合 / 数组
     */
    private void appendValue(StringBuilder sb, Object value) {
        if (value == null) {
            return;
        }
        if (value instanceof Collection) {
            for (Object item : (Collection<?>) value) {
                appendScalar(sb, item);
            }
        } else if (value instanceof Object[]) {
            for (Object item : (Object[]) value) {
                appendScalar(sb, item);
            }
        } else {
            appendScalar(sb, value);
        }
    }

    private void appendScalar(StringBuilder sb, Object item) {
        if (item == null) {
            return;
        }
        String s = String.valueOf(item).trim();
        if (s.isEmpty()) {
            return;
        }
        if (sb.length() > 0) {
            sb.append(SEPARATOR);
        }
        sb.append(s);
    }

    private boolean isEnabled(ResultFieldDef def) {
        return def.getStatus() == null || "ENABLED".equalsIgnoreCase(def.getStatus());
    }
}
