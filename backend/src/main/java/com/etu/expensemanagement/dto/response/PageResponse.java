package com.etu.expensemanagement.dto.response;

import java.util.List;

/**
 * One page of results, shaped to match the frontend's Page&lt;T&gt; contract
 * (a {@code content} array plus paging metadata). Page numbers are 0-based.
 *
 * <p>Built through {@link #of(List, int, int, long)} so the derived fields
 * ({@code totalPages}, {@code first}, {@code last}) stay consistent.
 */
public record PageResponse<T>(
        List<T> content,
        int number,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {

    /**
     * @param content       the rows on this page
     * @param page          0-based page index that was requested
     * @param size          page size that was requested (rows per page)
     * @param totalElements total number of rows across all pages
     */
    public static <T> PageResponse<T> of(List<T> content, int page, int size, long totalElements) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        boolean first = page <= 0;
        boolean last = totalPages == 0 || page >= totalPages - 1;
        return new PageResponse<>(content, page, size, totalElements, totalPages, first, last);
    }
}
