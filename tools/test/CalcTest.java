import com.dsh.monthcard.Calc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class CalcTest {

    static int failed = 0;

    static void eq(String what, long want, long got) {
        if (want == got) {
            System.out.println("  ok   " + what + " = " + got);
        } else {
            System.out.println("  FAIL " + what + " 期望 " + want + "，实际 " + got);
            failed++;
        }
    }

    static List<Long> days(long... v) {
        List<Long> out = new ArrayList<Long>();
        for (long x : v) out.add(Long.valueOf(x));
        return out;
    }

    public static void main(String[] a) {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));

        // 日期换算：2026-12-14 03:00 (+08:00) 是 1970 起第几天
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.DECEMBER, 14, 3, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        long expect = (c.getTimeInMillis() + c.getTimeZone().getOffset(c.getTimeInMillis())) / 86400000L;
        eq("epochDay(2026-12-14 03:00)", expect, Calc.epochDay(c.getTimeInMillis()));
        // 同一天 23:59 和 00:01 必须落在同一天
        Calendar e1 = (Calendar) c.clone();
        e1.set(Calendar.HOUR_OF_DAY, 23);
        e1.set(Calendar.MINUTE, 59);
        Calendar e2 = (Calendar) c.clone();
        e2.set(Calendar.HOUR_OF_DAY, 0);
        e2.set(Calendar.MINUTE, 1);
        eq("跨零点同一天", Calc.epochDay(e2.getTimeInMillis()), Calc.epochDay(e1.getTimeInMillis()));

        // 剩余天数：到期日含当天
        eq("left 到期当天", 1, Calc.left(100, 100));
        eq("left 明天到期", 2, Calc.left(101, 100));
        eq("left 过期", 0, Calc.left(99, 100));

        // 连续
        eq("连续 3 天(今天领了)", 3, Calc.streak(days(10, 11, 12), 12));
        eq("连续 3 天(今天还没领)", 3, Calc.streak(days(10, 11, 12), 13));
        eq("断签", 1, Calc.streak(days(10, 12), 12));
        eq("没领过", 0, Calc.streak(days(), 12));
        eq("只领了前天", 0, Calc.streak(days(11), 13));

        // 漏签
        eq("漏 1 天", 1, Calc.missed(days(10, 12), 10, 13));
        eq("一天没漏", 0, Calc.missed(days(10, 11, 12), 10, 13));
        eq("刚添加今天", 0, Calc.missed(days(13), 13, 13));
        eq("三天没领", 3, Calc.missed(days(), 10, 13));

        System.out.println(failed == 0 ? "\n全部通过" : "\n有 " + failed + " 项失败");
        if (failed > 0) System.exit(1);
    }
}
