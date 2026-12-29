package sis;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.StringJoiner;

/**
 * How bodies and numbers are written down. A ledger is made of bytes, so every
 * language, in every country, has to write them in the same way.
 */
public final class Text {
    private Text() {}

    /**
     * The text of a body, which gives it its name. A new kind of body only has
     * to say, in its toString, how it is written down.
     */
    public static String of(Object body) {
        if (body instanceof double[] numbers) return tuple(numbers);
        if (body instanceof Double number) return repr(number);
        return body.toString();
    }

    /** Several numbers in a row: (1.0, 0.5) */
    public static String tuple(double... numbers) {
        var out = new StringJoiner(", ", "(", numbers.length == 1 ? ",)" : ")");
        for (double x : numbers) out.add(repr(x));
        return out.toString();
    }

    /** The shortest number that is exactly this one: 0.1, 3.0, 1e-07. */
    public static String repr(double x) {
        if (!Double.isFinite(x)) return x != x ? "nan" : x < 0 ? "-inf" : "inf";
        BigDecimal exact = new BigDecimal(Math.abs(x)), near = exact;
        for (int size = 15; size <= 17; size++) {
            near = exact.round(new MathContext(size, RoundingMode.HALF_EVEN));
            if (near.doubleValue() == Math.abs(x)) break;
        }
        near = near.stripTrailingZeros();
        String digits = near.unscaledValue().toString();
        int power = x == 0 ? 0 : digits.length() - near.scale() - 1;
        if (power < -4 || power >= 16) {
            String rest = digits.length() > 1 ? "." + digits.substring(1) : "";
            return minus(x) + digits.charAt(0) + rest + exponent(power);
        }
        if (power < 0) return minus(x) + "0." + "0".repeat(-power - 1) + digits;
        digits += "0".repeat(Math.max(0, power + 2 - digits.length()));
        return minus(x) + digits.substring(0, power + 1) + "." + digits.substring(power + 1);
    }

    /** So many decimals: fixed(3.14159, 2) is 3.14 */
    public static String fixed(double x, int decimals) {
        return minus(x) + new BigDecimal(Math.abs(x))
                .setScale(decimals, RoundingMode.HALF_EVEN).toPlainString();
    }

    /** The same, and it always says its sign: +3.14 */
    public static String signed(double x, int decimals) {
        return (minus(x).isEmpty() ? "+" : "") + fixed(x, decimals);
    }

    /** With an exponent, one decimal and its sign: +3.1e+00 */
    public static String powers(double x) {
        var near = new BigDecimal(Math.abs(x)).round(new MathContext(2, RoundingMode.HALF_EVEN));
        String digits = (near.unscaledValue() + "0").substring(0, 2);
        int power = x == 0 ? 0 : near.precision() - near.scale() - 1;
        return (minus(x).isEmpty() ? "+" : "-") + digits.charAt(0) + "." + digits.charAt(1)
                + exponent(power);
    }

    private static String minus(double x) {
        return x < 0 || 1 / x < 0 ? "-" : "";
    }

    private static String exponent(int power) {
        return String.format(Locale.ROOT, "e%+03d", power);
    }

    /** Words separated by one space, whatever there was between them. */
    public static String squeeze(String text) {
        return text.strip().replaceAll("\\s+", " ");
    }

    /** One line on the screen, with the same digits in every country. */
    public static void print(String form, Object... values) {
        System.out.print(String.format(Locale.ROOT, form, values) + "\n");
    }
}
