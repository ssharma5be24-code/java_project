package com.parksmart.model;

import java.util.Collections;
import java.util.List;

/**
 * One page of a larger result set (generic, so it works for any row type).
 *
 * @param <T> the type of the items on the page
 */
public class Page<T> {

    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final long totalCount;

    public Page(List<T> items, int page, int pageSize, long totalCount) {
        if (page < 1 || pageSize < 1) {
            throw new IllegalArgumentException("page and pageSize must be >= 1");
        }
        this.items = Collections.unmodifiableList(items);
        this.page = page;
        this.pageSize = pageSize;
        this.totalCount = totalCount;
    }

    public List<T> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public int getTotalPages() {
        return (int) Math.max(1, (totalCount + pageSize - 1) / pageSize);
    }

    public boolean isHasPrevious() {
        return page > 1;
    }

    public boolean isHasNext() {
        return page < getTotalPages();
    }

    /** 1-based index of the first item on this page (for "Showing 26-50 of 120"). */
    public long getFirstItemNumber() {
        return totalCount == 0 ? 0 : (long) (page - 1) * pageSize + 1;
    }

    public long getLastItemNumber() {
        return Math.min(totalCount, (long) page * pageSize);
    }
}
