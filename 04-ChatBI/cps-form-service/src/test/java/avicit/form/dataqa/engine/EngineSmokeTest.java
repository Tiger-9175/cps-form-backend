package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 通用引擎冒烟测试：不依赖 ChatBI、指标表或数据库。
 * 直接运行 main 即可；后续可替换为 JUnit。
 */
public final class EngineSmokeTest {

    private EngineSmokeTest() {
    }

    public static void main(String[] args) {
        PlanExecutor executor = new PlanExecutor();

        // 数据集 1：人员（不同业务列名/角色）
        DataTable person = DataTable.builder("person")
                .column(ColumnMeta.of("姓名", ColumnType.STRING, ColumnRole.NAME))
                .column(ColumnMeta.of("工号", ColumnType.STRING, ColumnRole.ID))
                .row(Arrays.asList("黄俊虎", "1001"))
                .row(Arrays.asList("谢鸣超", "1002"))
                .row(Arrays.asList("宋贝妮", "1003"))
                .sourceType("SQL")
                .build();

        QueryPlan personPlan = QueryPlan.builder("person")
                .step(PlanStep.of("filter", params("column", "姓名", "operator", "eq", "value", "黄俊虎")))
                .step(PlanStep.of("project", params("columns", Arrays.asList("工号"))))
                .build();
        DataTable personResult = executor.execute(personPlan, person);
        assertEquals(1, personResult.size(), "人员过滤行数");
        assertEquals("1001", String.valueOf(personResult.getRows().get(0).get(0)), "黄俊虎工号");

        // 数据集 2：计划均衡（结构完全不同，复用同一执行器）
        DataTable planTable = DataTable.builder("plan")
                .column(ColumnMeta.of("责任人", ColumnType.STRING, ColumnRole.DIMENSION))
                .column(ColumnMeta.of("任务量", ColumnType.NUMBER, ColumnRole.MEASURE))
                .column(ColumnMeta.of("开始时间", ColumnType.DATE, ColumnRole.TIME))
                .row(Arrays.asList("黄俊虎", 50, "2026-09-11"))
                .row(Arrays.asList("谢鸣超", 3, "2026-09-14"))
                .row(Arrays.asList("童歆", 1, "2026-09-22"))
                .row(Arrays.asList("宋贝妮", 1, "2026-09-28"))
                .sourceType("API")
                .build();

        Map<String, Object> sums = new LinkedHashMap<>();
        sums.put("func", "sum");
        sums.put("column", "任务量");
        sums.put("alias", "任务量合计");
        QueryPlan aggPlan = QueryPlan.builder("plan")
                .step(PlanStep.of("aggregate", params(
                        "groupBy", Arrays.asList("责任人"),
                        "aggregations", Arrays.asList(sums))))
                .step(PlanStep.of("sort", params("column", "任务量合计", "desc", true)))
                .step(PlanStep.of("limit", params("limit", 10)))
                .build();
        DataTable aggResult = executor.execute(aggPlan, planTable);
        assertEquals(4, aggResult.size(), "责任人分组数");
        assertEquals("黄俊虎", String.valueOf(aggResult.getRows().get(0).get(0)), "分组首位");
        assertEquals(50.0, ((Number) aggResult.getRows().get(0).get(1)).doubleValue(), "任务量合计");

        // 排名：分组后按合计排名
        QueryPlan rankPlan = QueryPlan.builder("plan")
                .step(PlanStep.of("aggregate", params(
                        "groupBy", Arrays.asList("责任人"),
                        "aggregations", Arrays.asList(sums))))
                .step(PlanStep.of("rank", params(
                        "column", "任务量合计", "desc", true, "alias", "排名")))
                .build();
        DataTable rankResult = executor.execute(rankPlan, planTable);
        assertEquals(4, rankResult.size(), "排名行数");
        assertEquals("黄俊虎", String.valueOf(rankResult.getRows().get(0).get(0)), "排名首位");
        assertEquals(1, ((Number) rankResult.getRows().get(0).get(2)).intValue(), "第一名");

        // 过滤+派生+排序：证明算子可组合
        QueryPlan derivePlan = QueryPlan.builder("plan")
                .step(PlanStep.of("filter", params("column", "任务量", "operator", "gte", "value", 1)))
                .step(PlanStep.of("derive", params(
                        "alias", "任务量x2", "left", "任务量", "operator", "*", "right", 2)))
                .step(PlanStep.of("sort", params("column", "任务量x2", "desc", true)))
                .step(PlanStep.of("limit", params("limit", 2)))
                .build();
        DataTable deriveResult = executor.execute(derivePlan, planTable);
        assertEquals(2, deriveResult.size(), "派生后限行");
        assertEquals(100.0, ((Number) deriveResult.getRows().get(0).get(3)).doubleValue(), "派生值");

        System.out.println("ENGINE_SMOKE_PASS");
    }

    private static Map<String, Object> params(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return map;
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + "，expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + "，expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertEquals(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 1e-9) {
            throw new AssertionError(message + "，expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + "，expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertEquals(boolean expected, boolean actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + "，expected=" + expected + ", actual=" + actual);
        }
    }

    private static List<Object> row(Object... values) {
        return new ArrayList<>(Arrays.asList(values));
    }
}
