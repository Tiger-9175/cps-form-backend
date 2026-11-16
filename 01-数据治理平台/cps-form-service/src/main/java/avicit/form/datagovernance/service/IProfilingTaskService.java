package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.ProfilingTask;

import java.util.Map;

public interface IProfilingTaskService extends IService<ProfilingTask> {

    /**
     * 执行真实画像分析（P1 建设，2026-08-31）
     *
     * <p>基于 Oracle 元数据与实际数据执行列级统计：
     * 行数 / 去重数 / 空值数(率) / 零值数(率)，并计算列质量评分。
     * 流程：创建任务(RUNNING) → 读取列清单 → 分批动态 SQL 统计 →
     * 批量写入列结果 → 任务置 COMPLETED（异常则 FAILED）。</p>
     *
     * @param tableName 目标表名
     * @param tablespace 表所属 schema/owner（可为空，空时按当前用户查询）
     * @return {task: ProfilingTask, columns: List<ProfilingColumnResult>}
     */
    Map<String, Object> runProfiling(String tableName, String tablespace);
}
