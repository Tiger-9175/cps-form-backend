package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ChangeMonitorRuleCreateRequest;
import avicit.form.datagovernance.dto.ChangeMonitorRuleUpdateRequest;
import avicit.form.datagovernance.entity.ChangeMonitorRule;

import java.util.List;
import java.util.Map;

public interface IChangeMonitorRuleService {

    void createRule(ChangeMonitorRule entity);

    void updateRule(ChangeMonitorRule entity);

    void createRule(ChangeMonitorRuleCreateRequest request);

    void updateRule(Long id, ChangeMonitorRuleUpdateRequest request);

    void deleteRule(Long id);

    ChangeMonitorRule getRuleById(Long id);

    List<ChangeMonitorRule> getAllRules();

    List<ChangeMonitorRule> getEnabledRules();

    Map<String, Object> executeRule(Long ruleId, String operator);
}
