package dev.khmercraft.common.api;

import java.util.List;
import java.util.Objects;

/** Immutable 1-based page response for the versioned API collection shape. */
public record PageResponse<T>(List<T> items, int page, int limit, long total, boolean hasNext) {

    public PageResponse {
        Objects.requireNonNull(items, "items must not be null");
        items = List.copyOf(items);
        if (page < 1) {
            throw new IllegalArgumentException("page must be 1 or greater");
        }
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be 1 or greater");
        }
        if (total < 0) {
            throw new IllegalArgumentException("total must not be negative");
        }
        if (items.size() > limit) {
            throw new IllegalArgumentException("items must not exceed limit");
        }
        boolean expectedHasNext = ((long) page * limit) < total;
        if (hasNext != expectedHasNext) {
            throw new IllegalArgumentException("hasNext must match page, limit, and total");
        }
    }

    public PageResponse(List<T> items, int page, int limit, long total) {
        this(items, page, limit, total, ((long) page * limit) < total);
    }
}
