package com.example.ieaeassembler.recipe;

/** Validates that every distinct material describes the same whole batch. */
public final class BatchAmounts {
    private BatchAmounts() {
    }

    public static int crafts(long[] required, long[] supplied) {
        if (required.length == 0 || required.length != supplied.length) {
            return 0;
        }
        long crafts = -1;
        for (int i = 0; i < required.length; i++) {
            if (required[i] <= 0 || supplied[i] <= 0 || supplied[i] % required[i] != 0) {
                return 0;
            }
            long count = supplied[i] / required[i];
            if (count > Integer.MAX_VALUE || (crafts != -1 && crafts != count)) {
                return 0;
            }
            crafts = count;
        }
        return (int) crafts;
    }
}
