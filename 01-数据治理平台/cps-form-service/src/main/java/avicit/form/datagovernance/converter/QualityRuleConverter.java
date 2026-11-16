package avicit.form.datagovernance.converter;

import avicit.form.datagovernance.dto.QualityRuleCreateRequest;
import avicit.form.datagovernance.dto.QualityRuleUpdateRequest;
import avicit.form.datagovernance.entity.QualityRule;

/**
 * 质量规则对象转换器
 *
 * <p>实现类为手写 {@code QualityRuleConverterImpl}（@Component），
 * 不依赖 MapStruct processor —— 内网构建环境 processor 不生效曾导致
 * NoSuchBeanDefinition（2026-09-30 修复，弃用注解生成方式）。</p>
 */
public interface QualityRuleConverter {

    /** CreateRequest → Entity */
    QualityRule toEntity(QualityRuleCreateRequest request);

    /** UpdateRequest → 更新已有 Entity（非空字段覆盖） */
    void updateEntity(QualityRuleUpdateRequest request, QualityRule entity);
}
