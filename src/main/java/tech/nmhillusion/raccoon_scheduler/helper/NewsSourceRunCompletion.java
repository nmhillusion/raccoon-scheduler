package tech.nmhillusion.raccoon_scheduler.helper;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts every crawl source that has settled for a run — its task finished or it
 * could not be submitted at all — and runs the publish action exactly once when
 * the last one settles.
 *
 * created date: 2026-12-13
 */
public final class NewsSourceRunCompletion {
    private final int totalCount;
    private final Runnable publishAction;
    private final AtomicInteger settledCount = new AtomicInteger();

    public NewsSourceRunCompletion(int totalCount, Runnable publishAction) {
        this.totalCount = totalCount;
        this.publishAction = publishAction;
    }

    /**
     * Records one settled source and returns the number of sources settled so far.
     * The publish action runs on the thread that settles the last source.
     */
    public int settle() {
        final int currentSettledCount = settledCount.incrementAndGet();
        if (currentSettledCount == totalCount) {
            publishAction.run();
        }
        return currentSettledCount;
    }

    public int settledCount() {
        return settledCount.get();
    }
}
