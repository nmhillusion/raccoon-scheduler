package tech.nmhillusion.raccoon_scheduler.helper;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NewsSourceRunCompletionTest {
    @Test
    void doesNotPublishBeforeEverySourceSettles() {
        final AtomicInteger publishCount = new AtomicInteger();
        final NewsSourceRunCompletion runCompletion = new NewsSourceRunCompletion(3, publishCount::incrementAndGet);

        runCompletion.settle();
        runCompletion.settle();

        assertEquals(0, publishCount.get());
    }

    @Test
    void publishesOnceWhenTheLastSourceSettles() {
        final AtomicInteger publishCount = new AtomicInteger();
        final NewsSourceRunCompletion runCompletion = new NewsSourceRunCompletion(3, publishCount::incrementAndGet);

        runCompletion.settle();
        runCompletion.settle();
        runCompletion.settle();

        assertEquals(1, publishCount.get());
    }

    @Test
    void aSourceThatCouldNotBeSubmittedStillLetsTheRunPublish() {
        final AtomicInteger publishCount = new AtomicInteger();
        final NewsSourceRunCompletion runCompletion = new NewsSourceRunCompletion(3, publishCount::incrementAndGet);

        // two sources finished their task, the third one failed to submit
        assertEquals(1, runCompletion.settle());
        assertEquals(2, runCompletion.settle());
        assertEquals(3, runCompletion.settle());

        assertEquals(1, publishCount.get());
    }

    @Test
    void doesNotPublishAgainAfterAnExtraSettle() {
        final AtomicInteger publishCount = new AtomicInteger();
        final NewsSourceRunCompletion runCompletion = new NewsSourceRunCompletion(2, publishCount::incrementAndGet);

        runCompletion.settle();
        runCompletion.settle();
        runCompletion.settle();

        assertEquals(1, publishCount.get());
        assertEquals(3, runCompletion.settledCount());
    }

    @Test
    void reportsHowManySourcesHaveSettled() {
        final NewsSourceRunCompletion runCompletion = new NewsSourceRunCompletion(3, () -> {
        });

        assertEquals(0, runCompletion.settledCount());
        assertEquals(1, runCompletion.settle());
        assertEquals(2, runCompletion.settle());
        assertEquals(2, runCompletion.settledCount());
    }
}
