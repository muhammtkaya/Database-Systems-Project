package com.etu.expensemanagement.dto.response;

import java.util.List;

/**
 * A keyset (cursor) page, used for large, ever-growing, time-ordered lists such as the
 * approved/paid expense history. Unlike {@link PageResponse} there is deliberately no total
 * count and no page number: a {@code COUNT(*)} over a huge table is expensive, and keyset
 * paging only needs "is there more, and where do I continue from".
 *
 * @param content    the rows on this page (already ordered newest first)
 * @param nextCursor opaque token to pass back as {@code cursor} for the next page; null on the last page
 * @param hasNext    whether another page exists after this one
 */
public record CursorPage<T>(
        List<T> content,
        String nextCursor,
        boolean hasNext) {
}
