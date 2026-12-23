package com.hamrosociety.common.algorithm;

import java.util.Comparator;
import java.util.List;

/** Binary Search on a list already sorted by MergeSort, O(log n). Returns index or -1. */
public final class BinarySearch {
    private BinarySearch() {}

    public static <T, K> int find(List<T> sorted, K key, java.util.function.Function<T, K> keyExtractor, Comparator<? super K> comparator) {
        // TODO: compare with middle, discard half
        throw new UnsupportedOperationException("TODO");
    }
}
