package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.SensitiveDiscoveryTaskMapper;
import avicit.form.datagovernance.entity.SensitiveDiscoveryTask;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service

@DS("lcqd")
public class SensitiveDiscoveryTaskServiceImpl extends BaseServiceImpl<SensitiveDiscoveryTaskMapper, SensitiveDiscoveryTask> implements ISensitiveDiscoveryTaskService {

    /**
     * 与 Mapper 中 TO_DATE(..., 'YYYY-MM-DD HH24:MI:SS') 严格对应的时间格式。
     * 实体时间字段为 String，不可依赖会话 NLS，必须按此格式序列化。
     */
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public SensitiveDiscoveryTask startTask(Long id) {
        if (baseMapper.selectById(id) == null) {
            return null;
        }
        SensitiveDiscoveryTask patch = new SensitiveDiscoveryTask();
        patch.setId(id);
        patch.setStatus("RUNNING");
        patch.setStartTime(LocalDateTime.now().format(TS_FMT));
        baseMapper.updateById(patch);
        return baseMapper.selectById(id);
    }

    @Override
    public SensitiveDiscoveryTask stopTask(Long id) {
        if (baseMapper.selectById(id) == null) {
            return null;
        }
        SensitiveDiscoveryTask patch = new SensitiveDiscoveryTask();
        patch.setId(id);
        // CK_SDT_STATUS 约束仅允许 PENDING/RUNNING/COMPLETED/FAILED，停止即视为扫描完成
        patch.setStatus("COMPLETED");
        patch.setEndTime(LocalDateTime.now().format(TS_FMT));
        baseMapper.updateById(patch);
        return baseMapper.selectById(id);
    }
}
