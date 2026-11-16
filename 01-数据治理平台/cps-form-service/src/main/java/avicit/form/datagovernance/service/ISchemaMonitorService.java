package avicit.form.datagovernance.service;

import avicit.form.datagovernance.entity.ChangeLog;

import java.util.List;
import java.util.Map;

public interface ISchemaMonitorService {

    void dailyCheck();

    Map<String, Object> runChangeCheck(String scopeType, String scopeConfig);

    List<ChangeLog> getChangeLogs(ChangeLog entity);

    List<ChangeLog> getChangeLogsByPage(ChangeLog entity);

    int countChangeLogs(ChangeLog entity);

    void confirmChange(ChangeLog entity);

    void rejectChange(ChangeLog entity);

    void cancelObjection(ChangeLog entity);

    void batchConfirmChanges(List<Long> ids);

    void batchRejectChanges(List<Long> ids, String remark);

    List<ChangeLog> getChangesBySubscriber(String userId, int limit);

    Map<String, Object> getAuditReport(String period);
}
