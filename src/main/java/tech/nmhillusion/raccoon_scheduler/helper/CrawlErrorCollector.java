package tech.nmhillusion.raccoon_scheduler.helper;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Collects crawl errors as they happen across concurrent source tasks, so they
 * can be written to Firestore once at the end of a run.
 *
 * created date: 2026-11-22
 */
public final class CrawlErrorCollector {
    private final Queue<Map<String, Object>> errors = new ConcurrentLinkedQueue<>();

    /**
     * Builds one error entry in the shape written to the summary document. The
     * stack trace is captured here so callers only need the throwable and the run
     * timestamp.
     */
    public static Map<String, Object> buildErrorEntry(String sourceKey, Throwable error, String timestamp) {
        String stackTrace = "";
        try (final ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            error.printStackTrace(new PrintStream(baos));
            baos.flush();

            stackTrace = baos.toString(StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // formatting the trace must never hide the original error
        }

        final Map<String, Object> errorData = new LinkedHashMap<>();
        errorData.put("sourceKey", sourceKey);
        errorData.put("errorMessage", error.getMessage());
        errorData.put("stackTrace", stackTrace);
        errorData.put("timestamp", timestamp);
        return errorData;
    }

    public void add(Map<String, Object> error) {
        errors.add(Collections.unmodifiableMap(new LinkedHashMap<>(error)));
    }

    public List<Map<String, Object>> snapshot() {
        return List.copyOf(errors);
    }

    public void clear() {
        errors.clear();
    }
}
