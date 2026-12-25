package com.hamrosociety.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public final class PageUtil {

    private static final int MAX_SIZE = 100;

    private PageUtil() {
    }

    /** The order is fixed in each query, so users cannot sort by private columns. */
    public static Pageable of(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_SIZE));
    }
}
