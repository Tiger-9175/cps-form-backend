package avicit.form.dataproduct.common.api;

/** 分页参数归一化。 */
public final class DpPageParam {

    private DpPageParam() {
    }

    public static int pageNum(Integer value) {
        return value == null || value < 1 ? 1 : value;
    }

    public static int pageSize(Integer value) {
        if (value == null || value < 1) {
            return 20;
        }
        return Math.min(value, 200);
    }

    public static int offset(int pageNum, int pageSize) {
        return (pageNum - 1) * pageSize;
    }
}
