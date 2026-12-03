package io.github.tek0t0.signage.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Pagination helper for list endpoints. Page number and size come from the request (size capped at 100
 * by {@code spring.data.web.pageable.max-page-size}); the sort is always the endpoint's default sort plus
 * {@code id} as a tie-breaker, so equal values (e.g. two items with the same name) keep a stable order
 * across pages. The contract has no sort parameter, so a client-supplied sort is ignored.
 */
public final class Pagination {

    private static final Sort TIE_BREAKER = Sort.by("id");

    private Pagination() {}

    public static Pageable withStableSort(Pageable pageable, Sort defaultSort) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), defaultSort.and(TIE_BREAKER));
    }
}
