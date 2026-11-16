package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ChangeLogQueryDTO;

import java.util.List;
import java.util.Map;

public interface IChangeLogService {

    List<Map<String, Object>> queryChangeLogList(ChangeLogQueryDTO query);

    int countChangeLogList(ChangeLogQueryDTO query);
}
