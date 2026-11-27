package avicit.form.chatbinext.sql;

import avicit.form.chatbinext.dto.GeneratedSql;
import avicit.form.chatbinext.semantic.SemanticColumn;
import avicit.form.chatbinext.semantic.SemanticDataset;
import avicit.form.chatbinext.semantic.SemanticRegistry;
import avicit.form.chatbinext.semantic.SemanticRelation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 试点域受控 SQL 生成器。
 * 当前先保证可解释、可校验、可执行；LLM 生成器作为下一阶段替换/补充。
 */
@Component("chatBiNextPilotSqlGenerator")
public class PilotSqlGenerator {

    private final SemanticRegistry registry;

    public PilotSqlGenerator(SemanticRegistry registry) {
        this.registry = registry;
    }

    public GeneratedSql generate(String question) {
        String q = question == null ? "" : question.trim();
        if (q.isEmpty()) {
            throw new IllegalArgumentException("问题不能为空");
        }
        SemanticDataset dataset = chooseDataset(q);
        if (dataset == null) {
            throw new IllegalArgumentException("未找到匹配的试点数据集，请换一种说法");
        }

        String alias = "t";
        String from = dataset.qualifiedTable() + " " + alias;
        List<String> joins = new ArrayList<>();
        String groupExpr = null;
        String groupLabel = null;

        if (mentions(q, "业务域", "域") && "dg_object".equals(dataset.getCode())) {
            SemanticDataset domain = registry.dataset("dg_domain");
            SemanticRelation relation = registry.relation("dg_object", "dg_domain");
            if (domain != null && relation != null) {
                joins.add("JOIN " + domain.qualifiedTable() + " d ON "
                        + alias + "." + relation.getLeftColumn() + " = d." + relation.getRightColumn());
                groupExpr = "d.DOMAIN_NAME";
                groupLabel = "业务域";
            }
        } else if (mentions(q, "分类") && "rs_record".equals(dataset.getCode())) {
            SemanticDataset category = registry.dataset("rs_category");
            SemanticRelation relation = registry.relation("rs_record", "rs_category");
            if (category != null && relation != null) {
                joins.add("JOIN " + category.qualifiedTable() + " c ON "
                        + alias + "." + relation.getLeftColumn() + " = c." + relation.getRightColumn());
                groupExpr = "c.CATEGORY_NAME";
                groupLabel = "分类";
            }
        } else if (mentions(q, "模型") && "dg_logical_table".equals(dataset.getCode())) {
            SemanticDataset model = registry.dataset("dg_model");
            SemanticRelation relation = registry.relation("dg_logical_table", "dg_model");
            if (model != null && relation != null) {
                joins.add("JOIN " + model.qualifiedTable() + " m ON "
                        + alias + "." + relation.getLeftColumn() + " = m." + relation.getRightColumn());
                groupExpr = "m.MODEL_NAME";
                groupLabel = "模型";
            }
        } else if (mentions(q, "逻辑表", "表名") && "dg_logical_field".equals(dataset.getCode())) {
            SemanticDataset table = registry.dataset("dg_logical_table");
            SemanticRelation relation = registry.relation("dg_logical_field", "dg_logical_table");
            if (table != null && relation != null) {
                joins.add("JOIN " + table.qualifiedTable() + " lt ON "
                        + alias + "." + relation.getLeftColumn() + " = lt." + relation.getRightColumn());
                groupExpr = "lt.TABLE_NAME";
                groupLabel = "逻辑表";
            }
        } else if (mentions(q, "字段", "字段编码") && "rs_field_value".equals(dataset.getCode())) {
            groupExpr = alias + ".FIELD_KEY";
            groupLabel = "字段";
        }

        if (groupExpr == null) {
            if (mentions(q, "状态")) {
                groupExpr = alias + "." + statusColumn(dataset);
                groupLabel = "状态";
            } else if (mentions(q, "负责人", "责任人")) {
                groupExpr = hasColumn(dataset, "OWNER_USER") ? alias + ".OWNER_USER" : null;
                groupLabel = "负责人";
            } else if (mentions(q, "组织", "部门") && hasColumn(dataset, "OWNER_ORG")) {
                groupExpr = alias + ".OWNER_ORG";
                groupLabel = "组织";
            } else if (mentions(q, "统计视角", "视角") && hasColumn(dataset, "PERSPECTIVE")) {
                groupExpr = alias + ".PERSPECTIVE";
                groupLabel = "统计视角";
            } else if (mentions(q, "维度", "维度值") && hasColumn(dataset, "DIM_LABEL")) {
                groupExpr = alias + ".DIM_LABEL";
                groupLabel = "维度值";
            }
        }

        boolean count = mentions(q, "多少", "数量", "几条", "统计", "总数");
        // “多少条”默认问总数；只有明确“按/各/分组”才做分组
        boolean group = groupExpr != null && mentions(q, "按", "各", "分组");
        boolean top = mentions(q, "最多", "排名", "前几", "top", "TOP");

        StringBuilder sql = new StringBuilder("SELECT ");
        if (group) {
            sql.append(groupExpr).append(" AS \"名称\", COUNT(*) AS \"数量\"");
        } else if (count) {
            sql.append("COUNT(*) AS \"数量\"");
        } else {
            sql.append(selectColumns(dataset, alias));
        }
        sql.append(" FROM ").append(from);
        for (String join : joins) {
            sql.append(" ").append(join);
        }
        String where = where(q, dataset, alias);
        if (where != null) {
            sql.append(" WHERE ").append(where);
        }
        if (group) {
            sql.append(" GROUP BY ").append(groupExpr);
            sql.append(" ORDER BY \"数量\" DESC");
        } else if (mentions(q, "最近", "最新") && hasTime(dataset)) {
            sql.append(" ORDER BY ").append(alias).append(".").append(timeColumn(dataset)).append(" DESC");
        }
        int limit = group ? 20 : 50;
        sql.append(" FETCH FIRST ").append(limit).append(" ROWS ONLY");

        GeneratedSql result = new GeneratedSql();
        result.setSql(sql.toString());
        result.setDatasetCode(dataset.getCode());
        result.setDatasetName(dataset.getName());
        String action = group ? ("按" + (groupLabel == null ? "维度" : groupLabel) + "分组统计")
                : (count ? "统计数量" : "查询明细");
        result.setExplanation(action + "，数据集：" + dataset.getName()
                + "，仅使用语义模型白名单表。");
        return result;
    }

    private SemanticDataset chooseDataset(String q) {
        if (q.contains("业务对象") || q.contains("数据资产") || q.contains("资产对象")) {
            return registry.dataset("dg_object");
        }
        if (q.contains("业务域") || q.contains("数据域")) {
            return registry.dataset("dg_domain");
        }
        if (q.contains("逻辑字段") || q.contains("字段定义")) {
            return registry.dataset("dg_logical_field");
        }
        if (q.contains("逻辑表") || q.contains("模型表")) {
            return registry.dataset("dg_logical_table");
        }
        if (q.contains("数仓模型") || q.contains("逻辑模型") || q.contains("模型")) {
            return registry.dataset("dg_model");
        }
        if (q.contains("字段值") || q.contains("成果字段")) {
            return registry.dataset("rs_field_value");
        }
        if (q.contains("同步")) {
            return registry.dataset("rs_sync");
        }
        if (q.contains("统计快照") || q.contains("统计指标") || q.contains("指标快照")) {
            return registry.dataset("rs_stat");
        }
        if (q.contains("成果") || q.contains("共享")) {
            return registry.dataset("rs_record");
        }
        if (q.contains("分类")) {
            return registry.dataset("rs_category");
        }
        List<SemanticDataset> found = registry.search(q);
        return found.isEmpty() ? null : found.get(0);
    }

    private String selectColumns(SemanticDataset dataset, String alias) {
        List<String> columns = dataset.getDefaultColumns();
        if (columns == null || columns.isEmpty()) {
            return alias + ".*";
        }
        StringBuilder sb = new StringBuilder();
        for (String column : columns) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(alias).append(".\"").append(column).append("\"");
        }
        return sb.toString();
    }

    private String where(String q, SemanticDataset dataset, String alias) {
        List<String> filters = new ArrayList<>();
        if (q.contains("已发布") && "rs_record".equals(dataset.getCode())) {
            filters.add(alias + ".STATUS = 'PUBLISHED'");
        } else if (q.contains("草稿") && hasColumn(dataset, "STATUS")) {
            filters.add(alias + ".STATUS = 'DRAFT'");
        }
        if (q.contains("失败") && "rs_sync".equals(dataset.getCode())) {
            filters.add(alias + ".RESULT_STATUS = 'FAILED'");
        } else if (q.contains("成功") && "rs_sync".equals(dataset.getCode())) {
            filters.add(alias + ".RESULT_STATUS = 'SUCCESS'");
        }
        if (q.contains("今年") && "rs_record".equals(dataset.getCode())) {
            filters.add(alias + ".YEAR_NO = TO_CHAR(SYSDATE, 'YYYY')");
        } else if (q.contains("去年") && "rs_record".equals(dataset.getCode())) {
            filters.add(alias + ".YEAR_NO = TO_CHAR(ADD_MONTHS(SYSDATE, -12), 'YYYY')");
        }
        return filters.isEmpty() ? null : String.join(" AND ", filters);
    }

    private String statusColumn(SemanticDataset dataset) {
        if (hasColumn(dataset, "RESULT_STATUS")) {
            return "RESULT_STATUS";
        }
        return "STATUS";
    }

    private boolean hasColumn(SemanticDataset dataset, String name) {
        return dataset.column(name) != null;
    }

    private boolean hasTime(SemanticDataset dataset) {
        for (SemanticColumn column : dataset.getColumns()) {
            if ("TIME".equalsIgnoreCase(column.getRole())) {
                return true;
            }
        }
        return false;
    }

    private String timeColumn(SemanticDataset dataset) {
        for (SemanticColumn column : dataset.getColumns()) {
            if ("TIME".equalsIgnoreCase(column.getRole())) {
                return column.getName();
            }
        }
        return "CREATE_TIME";
    }

    private boolean mentions(String q, String... words) {
        String lower = q.toLowerCase(Locale.ROOT);
        for (String word : words) {
            if (lower.contains(word.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
