package avicit.form.dataproduct.common.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ThreadLocalRandom;

/** 编码生成：前缀-时间戳-随机数。 */
public final class DpCodeUtil {

    private DpCodeUtil() {
    }

    public static String next(String prefix) {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        int random = ThreadLocalRandom.current().nextInt(10000);
        return prefix + "-" + time + "-" + String.format("%04d", random);
    }
}
