package avicit.form.chatbi.service;

import java.util.Arrays;
import java.util.List;

/** ChatBI 规则编译器冒烟测试：不依赖数据库。 */
public final class ChatBiPlanCompilerTest {

    private ChatBiPlanCompilerTest() {
    }

    public static void main(String[] args) {
        ChatBiPlanCompiler compiler = new ChatBiPlanCompiler();
        List<String> columns = Arrays.asList("region", "amount");
        List<List<Object>> rows = Arrays.asList(
                Arrays.asList("north", 10),
                Arrays.asList("north", 10),
                Arrays.asList("south", 20));

        ChatBiPlanCompiler.Compiled share = compiler.compile("各region金额占比", columns, rows);
        assertNotNull(share, "share compiled");
        assertEquals(3, share.getRows().size(), "share rows");
        assertEquals(50.0, number(share.getRows().get(0).get(2)), "north share");

        ChatBiPlanCompiler.Compiled anomaly =
                compiler.compile("用1.5倍标准差识别金额异常", columns, rows);
        assertNotNull(anomaly, "anomaly compiled");
        assertEquals(3, anomaly.getRows().size(), "anomaly rows");

        if (compiler.compile("随便聊聊", columns, rows) != null) {
            throw new AssertionError("unsupported question should fallback");
        }
        System.out.println("CHATBI_PLAN_COMPILER_PASS");
    }

    private static void assertNotNull(Object value, String message) {
        if (value == null) {
            throw new AssertionError(message + ": null");
        }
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

    private static double number(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : Double.NaN;
    }
}
