package com.edusmart.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

/** Builds bounded {@link Pageable}s from request parameters with a whitelist of sort keys. */
public final class PageRequests {
    public static final int MAX_SIZE = 100;

    private PageRequests() {}

    public static Pageable of(int page, int size, String sortKey, Map<String, Sort> allowedSorts, Sort defaultSort) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        Sort sort = sortKey == null ? defaultSort : allowedSorts.getOrDefault(sortKey, defaultSort);
        return PageRequest.of(safePage, safeSize, sort);
    }

    public static Pageable of(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE), sort);
    }
}
