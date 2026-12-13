package tech.nmhillusion.raccoon_scheduler.helper;

import com.google.cloud.Timestamp;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NewsPageBoundaryPlannerTest {

    private static List<NewsPageBoundaryPlanner.Boundary> orderedItems(String... docIds) {
        final List<NewsPageBoundaryPlanner.Boundary> items = new ArrayList<>();
        for (int docIndex = 0; docIndex < docIds.length; ++docIndex) {
            // the list is already in read order, so the timestamp only has to be non-null
            items.add(new NewsPageBoundaryPlanner.Boundary(
                    Timestamp.ofTimeSecondsAndNanos(1_800_000_000L - docIndex, 0),
                    docIds[docIndex]
            ));
        }
        return items;
    }

    @Test
    void exactMultipleKeepsTheLastItemOfEveryPage() {
        final List<NewsPageBoundaryPlanner.Boundary> boundaries =
                NewsPageBoundaryPlanner.plan(orderedItems("a", "b", "c", "d"), 2);

        assertEquals(2, boundaries.size(), "two complete pages need two boundaries");
        assertEquals("b", boundaries.get(0).docId());
        assertEquals("d", boundaries.get(1).docId());
    }

    @Test
    void partialTailPageHasNoBoundary() {
        final List<NewsPageBoundaryPlanner.Boundary> boundaries =
                NewsPageBoundaryPlanner.plan(orderedItems("a", "b", "c", "d", "e"), 2);

        assertEquals(2, boundaries.size(), "the partial tail page must not produce a boundary");
        assertEquals("b", boundaries.get(0).docId());
        assertEquals("d", boundaries.get(1).docId());
    }

    @Test
    void fewerItemsThanOnePageHasNoBoundary() {
        assertTrue(NewsPageBoundaryPlanner.plan(orderedItems("a", "b", "c"), 20).isEmpty());
    }

    @Test
    void emptyCollectionHasNoBoundary() {
        assertTrue(NewsPageBoundaryPlanner.plan(new ArrayList<>(), 20).isEmpty());
    }

    @Test
    void missingItemListHasNoBoundary() {
        assertTrue(NewsPageBoundaryPlanner.plan(null, 20).isEmpty());
    }

    @Test
    void tiedPublishedTimestampsKeepTheReadOrder() {
        final Timestamp sameInstant = Timestamp.ofTimeSecondsAndNanos(1_800_000_000L, 0);
        final List<NewsPageBoundaryPlanner.Boundary> items = List.of(
                new NewsPageBoundaryPlanner.Boundary(sameInstant, "id-c"),
                new NewsPageBoundaryPlanner.Boundary(sameInstant, "id-b"),
                new NewsPageBoundaryPlanner.Boundary(sameInstant, "id-a")
        );

        final List<NewsPageBoundaryPlanner.Boundary> boundaries = NewsPageBoundaryPlanner.plan(items, 2);

        assertEquals(1, boundaries.size());
        assertEquals("id-b", boundaries.get(0).docId(), "ties must not be re-sorted or de-duplicated");
    }

    @Test
    void pageSizeOfOneKeepsEveryItem() {
        final List<NewsPageBoundaryPlanner.Boundary> boundaries =
                NewsPageBoundaryPlanner.plan(orderedItems("a", "b", "c"), 1);

        assertEquals(3, boundaries.size());
        assertEquals("a", boundaries.get(0).docId());
        assertEquals("c", boundaries.get(2).docId());
    }

    @Test
    void boundaryKeepsThePublishedInstant() {
        final Timestamp publishedAt = Timestamp.ofTimeSecondsAndNanos(1_700_000_000L, 500_000_000);
        final List<NewsPageBoundaryPlanner.Boundary> boundaries = NewsPageBoundaryPlanner.plan(
                List.of(
                        new NewsPageBoundaryPlanner.Boundary(publishedAt, "first"),
                        new NewsPageBoundaryPlanner.Boundary(publishedAt, "second")
                ),
                1
        );

        assertEquals(publishedAt, boundaries.get(0).pubDateTs());
        assertEquals(Instant.ofEpochSecond(1_700_000_000L, 500_000_000), boundaries.get(0).pubDateTs().toDate().toInstant());
    }

    @Test
    void nonPositivePageSizeIsRejected() {
        final List<NewsPageBoundaryPlanner.Boundary> items = orderedItems("a");

        assertThrows(IllegalArgumentException.class, () -> NewsPageBoundaryPlanner.plan(items, 0));
        assertThrows(IllegalArgumentException.class, () -> NewsPageBoundaryPlanner.plan(items, -20));
    }
}
