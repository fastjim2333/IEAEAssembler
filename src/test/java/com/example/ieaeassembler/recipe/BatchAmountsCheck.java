package com.example.ieaeassembler.recipe;

/** Dependency-free checks for the batch ownership boundary. */
public final class BatchAmountsCheck {
    public static void main(String[] args) {
        check(1, new long[]{3, 2}, new long[]{3, 2});
        check(4, new long[]{3, 2}, new long[]{12, 8});
        check(0, new long[]{3, 2}, new long[]{12, 6});
        check(0, new long[]{3, 2}, new long[]{13, 8});
        check(0, new long[]{3, 2}, new long[]{12, 0});
        check(0, new long[]{0}, new long[]{1});
        check(0, new long[]{1}, new long[]{(long) Integer.MAX_VALUE + 1});
        check(0, new long[]{}, new long[]{});
        check(0, new long[]{1}, new long[]{});
        check(Integer.MAX_VALUE, new long[]{2}, new long[]{2L * Integer.MAX_VALUE});
        System.out.println("Batch amount checks passed (10 cases)");
    }

    private static void check(int expected, long[] required, long[] supplied) {
        int actual = BatchAmounts.crafts(required, supplied);
        if (actual != expected) {
            throw new AssertionError("Expected " + expected + " crafts, got " + actual);
        }
    }
}
