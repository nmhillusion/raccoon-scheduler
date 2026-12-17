package tech.nmhillusion.raccoon_scheduler.helper;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.time.Duration;

/**
 * Checks whether a rewritten cover image URL actually resolves before the
 * crawler stores it. Uses a short-range GET because some CDNs reject HEAD,
 * and a bounded client so a slow source cannot stall a crawl thread.
 */
public final class CoverImageUrlVerifier {
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(5))
            .readTimeout(Duration.ofSeconds(5))
            .writeTimeout(Duration.ofSeconds(5))
            .callTimeout(Duration.ofSeconds(10))
            .build();

    private CoverImageUrlVerifier() {
    }

    public static boolean isAccessible(String url) {
        try (Response response = CLIENT.newCall(
                new Request.Builder()
                        .url(url)
                        .header("Range", "bytes=0-0")
                        .get()
                        .build()
        ).execute()) {
            // no body read on purpose: a server ignoring Range would send the full image
            return response.isSuccessful();
        } catch (Exception ex) {
            return false;
        }
    }
}
