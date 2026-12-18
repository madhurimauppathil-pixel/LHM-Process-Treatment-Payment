package lhm.common;

/** Rounding and comparison of amounts of money (the design uses double, see section 4 of the report). */
public final class Money {

    private static final double TOLERANCE = 0.005;

    private Money() {
    }

    /** Rounds to two decimals (pence). */
    public static double round2(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }

    /** OCL "=" for amounts: equal when they differ by less than half a penny. */
    public static boolean same(double a, double b) {
        return Math.abs(a - b) < TOLERANCE;
    }
}
