package tech.nmhillusion.raccoon_scheduler.helper;

import com.google.cloud.Timestamp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Derives the page boundaries the reader needs from the items in read order:
 * only the last item of every complete page is kept, so page {@code n} can be
 * opened with one {@code startAfter} query instead of walking pages
 * {@code 1..n-1}. The partial tail page needs no boundary: it is whatever comes
 * after the last stored one.
 * <p>
 * created date: 2026-12-13
 */
public final class NewsPageBoundaryPlanner {

    /**
     * One item as it appears in the ordered read: the published timestamp is the
     * sort key and the document id is Firestore's tie breaker.
     */
    public record Boundary(Timestamp pubDateTs, String docId) {
    }

    private NewsPageBoundaryPlanner() {
    }

    /**
     * @param orderedItems items in the exact order the reader pages through them
     *                     ({@code pubDateTs DESC}, then {@code __name__ DESC})
     * @param pageSize     number of items per page
     * @return the last item of each complete page, in read order
     */
    public static List<Boundary> plan(List<Boundary> orderedItems, int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("page size must be positive, but was " + pageSize);
        }
        if (null == orderedItems || orderedItems.size() < pageSize) {
            return Collections.emptyList();
        }

        final List<Boundary> boundaries = new ArrayList<>();
        for (int lastItemIndex = pageSize - 1; lastItemIndex < orderedItems.size(); lastItemIndex += pageSize) {
            boundaries.add(orderedItems.get(lastItemIndex));
        }

        return boundaries;
    }
}
