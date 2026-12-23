package com.hamrosociety.common.algorithm;

import java.util.Comparator;
import java.util.List;

/** Stable Merge Sort, O(n log n). Used to order payments, members, expenses, complaints. */
public final class MergeSort {
    private MergeSort() {}

    public static <T> List<T> sort(List<T> data, Comparator<? super T> comparator) {
        // TODO: divide, recursively sort halves, merge (stable)
        throw new UnsupportedOperationException("TODO");
    }
}
