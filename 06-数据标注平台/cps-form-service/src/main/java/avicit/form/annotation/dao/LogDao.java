package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnOperationLog;

/** 操作日志 DAO（XML: dao/LogMapper.xml）。 */
public interface LogDao {

    int insert(AnOperationLog log);
}
