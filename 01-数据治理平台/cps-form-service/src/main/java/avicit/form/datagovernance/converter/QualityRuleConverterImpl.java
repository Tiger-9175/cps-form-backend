package avicit.form.datagovernance.converter;

import avicit.form.datagovernance.dto.QualityRuleCreateRequest;
import avicit.form.datagovernance.dto.QualityRuleUpdateRequest;
import avicit.form.datagovernance.entity.QualityRule;
import org.springframework.stereotype.Component;

/**
 * 质量规则对象转换器实现（手写 @Component，不依赖 MapStruct processor）。
 *
 * <p>方法体逐字对应原 MapStruct 生成物逻辑（2026-09-30）：
 * toEntity 对 null 入参返回 null，11 个字段全量 setter 拷贝；
 * updateEntity 对 null 入参直接 return，11 个字段全量覆盖
 * （源工程原状，全量覆盖即原行为，不得改动语义）。</p>
 */
@Component
public class QualityRuleConverterImpl implements QualityRuleConverter {

    @Override
    public QualityRule toEntity(QualityRuleCreateRequest request) {
        if (request == null) {
            return null;
        }

        QualityRule qualityRule = new QualityRule();

        qualityRule.setRuleName(request.getRuleName());
        qualityRule.setRuleType(request.getRuleType());
        qualityRule.setDescription(request.getDescription());
        qualityRule.setCheckLogicDesc(request.getCheckLogicDesc());
        qualityRule.setTablespaceFilter(request.getTablespaceFilter());
        qualityRule.setTableFilter(request.getTableFilter());
        qualityRule.setColumnPattern(request.getColumnPattern());
        qualityRule.setSeverity(request.getSeverity());
        qualityRule.setEnabled(request.getEnabled());
        qualityRule.setCustomSql(request.getCustomSql());
        qualityRule.setThresholdConfig(request.getThresholdConfig());

        return qualityRule;
    }

    @Override
    public void updateEntity(QualityRuleUpdateRequest request, QualityRule entity) {
        if (request == null) {
            return;
        }

        entity.setRuleName(request.getRuleName());
        entity.setRuleType(request.getRuleType());
        entity.setDescription(request.getDescription());
        entity.setCheckLogicDesc(request.getCheckLogicDesc());
        entity.setTablespaceFilter(request.getTablespaceFilter());
        entity.setTableFilter(request.getTableFilter());
        entity.setColumnPattern(request.getColumnPattern());
        entity.setSeverity(request.getSeverity());
        entity.setEnabled(request.getEnabled());
        entity.setCustomSql(request.getCustomSql());
        entity.setThresholdConfig(request.getThresholdConfig());
    }
}
