package avicit.form.resultshare.dto;

import avicit.form.resultshare.common.ResultShareException;

import java.util.HashMap;
import java.util.Map;

/**
 * 字段类型码枚举（12 种）。
 *
 * <p>对齐 02-架构设计 §12.2 与 01-PRD §5.1 的定型清单：</p>
 * <pre>
 * TEXT / TEXTAREA / RICH_TEXT / NUMBER / DATE / DATETIME /
 * SELECT / MULTI_SELECT / USER / ORG / ATTACHMENT / TAGS
 * </pre>
 *
 * <h3>语义要点（不可违背）</h3>
 * <ul>
 *   <li>{@link #ATTACHMENT} 是"槽位"语义，<b>不写入</b> {@code RESULT_FIELD_VALUE}，
 *       落 {@code RESULT_ATTACHMENT}（其 {@code fieldKey} 即"材料类别"）。</li>
 *   <li>{@link #USER} / {@link #ORG} 本期<b>无人员/组织数据源，降级为 {@link #TEXT}</b>（决策 A5）。</li>
 * </ul>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public enum FieldTypeEnum {

    /** 单行文本 */
    TEXT("TEXT", "单行文本", false, false, true),
    /** 多行文本 */
    TEXTAREA("TEXTAREA", "多行文本", false, false, true),
    /** 富文本（HTML 字符串） */
    RICH_TEXT("RICH_TEXT", "富文本", false, false, true),
    /** 数字 */
    NUMBER("NUMBER", "数字", false, false, false),
    /** 日期（yyyy-MM-dd） */
    DATE("DATE", "日期", false, false, false),
    /** 日期时间（yyyy-MM-dd HH:mm:ss） */
    DATETIME("DATETIME", "日期时间", false, false, false),
    /** 下拉单选 */
    SELECT("SELECT", "下拉单选", true, false, false),
    /** 下拉多选 */
    MULTI_SELECT("MULTI_SELECT", "下拉多选", true, true, false),
    /** 人员（本期降级 TEXT） */
    USER("USER", "人员", true, false, false),
    /** 单位（本期降级 TEXT） */
    ORG("ORG", "单位", true, false, false),
    /** 附件（槽位语义，不入值表） */
    ATTACHMENT("ATTACHMENT", "附件", false, false, false),
    /** 标签（多值） */
    TAGS("TAGS", "标签", false, true, false);

    /** code -> 枚举 查表（避免每次 values() 遍历） */
    private static final Map<String, FieldTypeEnum> LOOKUP = new HashMap<String, FieldTypeEnum>(16);

    static {
        for (FieldTypeEnum t : values()) {
            LOOKUP.put(t.code, t);
        }
    }

    private final String code;
    private final String label;
    private final boolean optionBased;
    private final boolean multiValue;
    private final boolean textLike;

    FieldTypeEnum(String code, String label, boolean optionBased, boolean multiValue, boolean textLike) {
        this.code = code;
        this.label = label;
        this.optionBased = optionBased;
        this.multiValue = multiValue;
        this.textLike = textLike;
    }

    /**
     * 按类型码解析枚举（大小写不敏感）。
     *
     * @param code 类型码，如 {@code TEXT}
     * @return 对应枚举
     * @throws ResultShareException 未知或为空的类型码
     */
    public static FieldTypeEnum of(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new ResultShareException("不支持的字段类型: 空值");
        }
        FieldTypeEnum t = LOOKUP.get(code.trim().toUpperCase());
        if (t == null) {
            throw new ResultShareException("不支持的字段类型: " + code);
        }
        return t;
    }

    /** 是否为合法的类型码（不抛异常） */
    public static boolean isValid(String code) {
        return code != null && LOOKUP.containsKey(code.trim().toUpperCase());
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** 是否依赖"选项来源"（SELECT / MULTI_SELECT / USER / ORG） */
    public boolean isOptionBased() {
        return optionBased;
    }

    /** 是否为多值字段（EAV 中一字段多行） */
    public boolean isMultiValue() {
        return multiValue;
    }

    /** 是否为文本类（用于 SEARCH_TEXT 聚合与列表渲染） */
    public boolean isTextLike() {
        return textLike;
    }

    /** 是否为附件类字段（槽位语义） */
    public boolean isAttachment() {
        return this == ATTACHMENT;
    }

    /** 是否写入值表（ATTACHMENT 不写入，见 §12.2） */
    public boolean isValueStored() {
        return this != ATTACHMENT;
    }

    /** 本期 USER / ORG 是否降级为 TEXT（决策 A5） */
    public boolean isDowngradedToText() {
        return this == USER || this == ORG;
    }

    /** 落库时实际使用的类型码（USER/ORG -> TEXT） */
    public String effectiveStorageCode() {
        return isDowngradedToText() ? TEXT.code : code;
    }
}
