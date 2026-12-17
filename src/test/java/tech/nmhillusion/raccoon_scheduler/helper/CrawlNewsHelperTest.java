package tech.nmhillusion.raccoon_scheduler.helper;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import tech.nmhillusion.raccoon_scheduler.entity.news.NewsEntity;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class CrawlNewsHelperTest {

    private static JSONObject jsonObjectOf(String rawJson) {
        return new JSONObject(rawJson);
    }

    @Test
    void itemListReadsAnArrayOfItems() {
        final JSONObject channel = jsonObjectOf("""
                {"item": [{"title": "first"}, {"title": "second"}]}
                """);

        final List<JSONObject> items = CrawlNewsHelper.optItemList(channel, "item");

        assertEquals(2, items.size());
        assertEquals("first", items.get(0).optString("title"));
        assertEquals("second", items.get(1).optString("title"));
    }

    @Test
    void itemListReadsASingleItemObject() {
        // org.json collapses a one-element array into an object
        final JSONObject channel = jsonObjectOf("""
                {"item": {"title": "only entry"}}
                """);

        final List<JSONObject> items = CrawlNewsHelper.optItemList(channel, "item");

        assertEquals(1, items.size(), "a one-entry feed must still yield its item");
        assertEquals("only entry", items.get(0).optString("title"));
    }

    @Test
    void itemListIsEmptyWhenTheKeyIsMissing() {
        assertTrue(CrawlNewsHelper.optItemList(jsonObjectOf("{\"channel\": {}}"), "item").isEmpty());
    }

    @Test
    void itemListIsEmptyWhenTheParentIsMissing() {
        assertTrue(CrawlNewsHelper.optItemList(null, "item").isEmpty());
    }

    @Test
    void itemListSkipsEntriesThatAreNotObjects() {
        final JSONObject channel = jsonObjectOf("""
                {"item": ["not an item", {"title": "real item"}]}
                """);

        final List<JSONObject> items = CrawlNewsHelper.optItemList(channel, "item");

        assertEquals(1, items.size());
        assertEquals("real item", items.get(0).optString("title"));
    }

    @Test
    void atomDescriptionPrefersContent() {
        final JSONObject entry = jsonObjectOf("""
                {"content": {"content": "full body"}, "summary": "short"}
                """);

        assertEquals("full body", CrawlNewsHelper.obtainAtomDescription(entry));
    }

    @Test
    void atomDescriptionFallsBackToSummary() {
        assertEquals("short", CrawlNewsHelper.obtainAtomDescription(jsonObjectOf("{\"summary\": \"short\"}")));
    }

    @Test
    void atomDescriptionFallsBackToDescription() {
        assertEquals("plain", CrawlNewsHelper.obtainAtomDescription(jsonObjectOf("{\"description\": \"plain\"}")));
    }

    @Test
    void atomDescriptionIsEmptyWhenNothingIsPresent() {
        assertEquals("", CrawlNewsHelper.obtainAtomDescription(jsonObjectOf("{}")));
        assertEquals("", CrawlNewsHelper.obtainAtomDescription(null));
    }

    @Test
    void atomDescriptionSurvivesAnEntryWithoutContentElement() {
        // the previous code called optJSONObject("content").optString(...) and threw here
        final JSONObject entry = jsonObjectOf("""
                {"title": "no content element", "summary": "fallback body"}
                """);

        assertDoesNotThrow(() -> CrawlNewsHelper.obtainAtomDescription(entry));
        assertEquals("fallback body", CrawlNewsHelper.obtainAtomDescription(entry));
    }

    @Test
    void atomLinkReadsADirectHref() {
        assertEquals("https://example.com/article", CrawlNewsHelper.parseAtomLink(jsonObjectOf("""
                {"link": {"href": "https://example.com/article"}}
                """)));
    }

    @Test
    void atomLinkReadsAWrappedHref() {
        assertEquals("https://example.com/article", CrawlNewsHelper.parseAtomLink(jsonObjectOf("""
                {"link": {"$": {"href": "https://example.com/article"}}}
                """)));
    }

    @Test
    void atomLinkIsNullWhenTheEntryHasNoLink() {
        assertNull(CrawlNewsHelper.parseAtomLink(jsonObjectOf("""
                {"title": "no link"}
                """)));
        assertNull(CrawlNewsHelper.parseAtomLink(jsonObjectOf("""
                {"link": {"href": ""}}
                """)));
        assertNull(CrawlNewsHelper.parseAtomLink(null));
    }

    @Test
    void sourceFromLinkReadsTheHostFromAUrlWithPath() {
        assertEquals("vnexpress.net", CrawlNewsHelper.parseSourceFromLink("https://vnexpress.net/kinh-doanh/article.html"));
    }

    @Test
    void sourceFromLinkKeepsTheHostWhenTheUrlHasNoPath() {
        // the previous code called substring(0, -1) and threw here
        assertDoesNotThrow(() -> CrawlNewsHelper.parseSourceFromLink("https://example.com"));
        assertEquals("example.com", CrawlNewsHelper.parseSourceFromLink("https://example.com"));
        assertEquals("example.com", CrawlNewsHelper.parseSourceFromLink("http://example.com"));
    }

    @Test
    void sourceFromLinkIsNullWhenTheLinkIsMissing() {
        assertNull(CrawlNewsHelper.parseSourceFromLink(null));
    }

    @Test
    void deZoomRemovesTheWholeZoomDimensionSegment() {
        final NewsEntity newsEntity = new NewsEntity().setDescription("");
        final JSONObject itemJson = jsonObjectOf("""
                {"media:content": {"url": "https://vietbao.vn/zoom/480x288/uploads/images/2026/12/15/anh-man-hinh-2026-12-15-luc-053136-1797287527.png"}}
                """);

        assertEquals(
                "https://vietbao.vn/uploads/images/2026/12/15/anh-man-hinh-2026-12-15-luc-053136-1797287527.png",
                CrawlNewsHelper.obtainCoverImageFromNews(newsEntity, itemJson, url -> true)
        );
    }

    @Test
    void deZoomFallsBackToOriginalWhenRewrittenUrlIsNotAccessible() {
        final NewsEntity newsEntity = new NewsEntity().setDescription("");
        final JSONObject itemJson = jsonObjectOf("""
                {"media:content": {"url": "https://vietbao.vn/zoom/480x288/uploads/images/2026/12/15/anh-man-hinh-2026-12-15-luc-053136-1797287527.png"}}
                """);

        assertEquals(
                "https://vietbao.vn/zoom/480x288/uploads/images/2026/12/15/anh-man-hinh-2026-12-15-luc-053136-1797287527.png",
                CrawlNewsHelper.obtainCoverImageFromNews(newsEntity, itemJson, url -> false)
        );
    }

    @Test
    void coverUrlIsNotProbedWhenItWasNotRewritten() {
        final NewsEntity newsEntity = new NewsEntity().setDescription("");
        final JSONObject itemJson = jsonObjectOf("""
                {"image": "https://vnexpress.net/cover.png"}
                """);
        final AtomicBoolean probed = new AtomicBoolean(false);

        assertEquals(
                "https://vnexpress.net/cover.png",
                CrawlNewsHelper.obtainCoverImageFromNews(newsEntity, itemJson, url -> {
                    probed.set(true);
                    return false;
                })
        );
        assertFalse(probed.get());
    }
}
