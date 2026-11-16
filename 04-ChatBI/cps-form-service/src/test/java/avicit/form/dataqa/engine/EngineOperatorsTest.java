package avicit.form.dataqa.engine;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** share/anomaly 通用算子冒烟测试，不依赖 ChatBI。 */
public final class EngineOperatorsTest {

    private EngineOperatorsTest() {
    }

    public static void main(String[] args) {
        PlanExecutor executor = new PlanExecutor();
        DataTable table = DataTable.builder("sales")
                .column(ColumnMeta.of("region", ColumnType.STRING, ColumnRole.DIMENSION))
                .column(ColumnMeta.of("owner", ColumnType.STRING, ColumnRole.NAME))
                .column(ColumnMeta.of("amount", ColumnType.NUMBER, ColumnRole.MEASURE))
                .row(Arrays.asList("north", "a", 10))
                .row(Arrays.asList("north", "b", 10))
                .row(Arrays.asList("south", "c", 20))
                .build();

        QueryPlan sharePlan = QueryPlan.of("sales",
                PlanStep.of("share", params("column", "amount",
                        "groupBy", Arrays.asList("region"), "alias", "share")));
        DataTable shared = executor.execute(sharePlan, table);
        assertEquals(3, shared.size(), "share rows");
        assertEquals(50.0, ((Number) shared.getRows().get(0).get(3)).doubleValue(), "north share");
        assertEquals(100.0, ((Number) shared.getRows().get(2).get(3)).doubleValue(), "south share");

        DataTable anomalyTable = DataTable.builder("metrics")
                .column(ColumnMeta.of("name", ColumnType.STRING, ColumnRole.DIMENSION))
                .column(ColumnMeta.of("value", ColumnType.NUMBER, ColumnRole.MEASURE))
                .row(Arrays.asList("a", 1))
                .row(Arrays.asList("b", 2))
                .row(Arrays.asList("c", 100))
                .build();
        QueryPlan anomalyPlan = QueryPlan.of("metrics",
                PlanStep.of("anomaly", params("column", "value", "threshold", 1.0,
                        "markColumn", "flag", "reasonColumn", "reason")));
        DataTable anomaly = executor.execute(anomalyPlan, anomalyTable);
        assertEquals(3, anomaly.size(), "anomaly rows");
        assertEquals(0, ((Number) anomaly.getRows().get(0).get(2)).intValue(), "normal");
        assertEquals(1, ((Number) anomaly.getRows().get(2).get(2)).intValue(), "anomaly");

        System.out.println("ENGINE_OPERATORS_PASS");
    }

    private static Map<String, Object> params(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertEquals(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 1e-9) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }
}
