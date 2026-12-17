package tech.nmhillusion.raccoon_scheduler.helper;

import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.lang.Nullable;
import tech.nmhillusion.n2mix.constant.FileExtensionConstant;
import tech.nmhillusion.n2mix.validator.StringValidator;
import tech.nmhillusion.raccoon_scheduler.entity.news.NewsEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * date: 2022-09-25
 * <p>
 * created-by: nmhillusion
 */

public class CrawlNewsHelper {

    @Nullable
    public static <T> T getItemAt0(List<T> items) {
        if (null == items || items.isEmpty()) {
            return null;
        }

        return items.get(0);
    }

    @Nullable
    public static <T> T getItemAt0(JSONArray items, Class<T> classOfItem) {
        if (null == items || items.isEmpty()) {
            return null;
        }

        return classOfItem.cast(items.get(0));
    }

    @Nullable
    public static String parseLinkFromFeed(Object link) {
        if (null == link) {
            return null;
        }

        if (link instanceof final JSONObject linkJson) {
            if (linkJson.has("$")) {
                return linkJson.getJSONObject("$").getString("href");
            }
        } else if (link instanceof String) {
            return String.valueOf(link);
        }
        return null;
    }

    /**
     * A feed that holds exactly one entry is rendered by org.json as an object
     * instead of a one-element array, so the two shapes have to be accepted the
     * same way. A missing key or a missing parent means "no items", never an
     * exception: one malformed feed must not skip the whole source.
     */
    public static List<JSONObject> optItemList(@Nullable JSONObject parent, String key) {
        if (null == parent) {
            return Collections.emptyList();
        }

        final JSONArray items = parent.optJSONArray(key);
        if (null != items) {
            final List<JSONObject> parsedItems = new ArrayList<>(items.length());
            for (int itemIndex = 0; itemIndex < items.length(); ++itemIndex) {
                final JSONObject itemJson = items.optJSONObject(itemIndex);
                if (null != itemJson) {
                    parsedItems.add(itemJson);
                }
            }
            return parsedItems;
        }

        final JSONObject singleItem = parent.optJSONObject(key);
        return null == singleItem ? Collections.emptyList() : List.of(singleItem);
    }

    /**
     * Atom entries may omit the content element entirely; the description is
     * resolved from content, then summary, then description.
     */
    public static String obtainAtomDescription(@Nullable JSONObject entryJson) {
        if (null == entryJson) {
            return "";
        }

        final List<String> candidates = List.of(
                readNestedText(entryJson.optJSONObject("content"), "content"),
                entryJson.optString("summary"),
                entryJson.optString("description")
        );

        return candidates
                .stream()
                .filter(candidate -> !StringValidator.isBlank(candidate))
                .findFirst()
                .orElse("");
    }

    /**
     * Atoms express the entry link either directly as an attribute or under the
     * wrapper that org.json produces for elements carrying attributes.
     */
    @Nullable
    public static String parseAtomLink(@Nullable JSONObject entryJson) {
        if (null == entryJson) {
            return null;
        }

        final JSONObject linkJson = entryJson.optJSONObject("link");
        if (null == linkJson) {
            return null;
        }

        final String directHref = linkJson.optString("href");
        if (!StringValidator.isBlank(directHref)) {
            return directHref;
        }

        final JSONObject wrappedLink = linkJson.optJSONObject("$");
        return null == wrappedLink ? null : wrappedLink.optString("href", null);
    }

    private static String readNestedText(@Nullable JSONObject parent, String key) {
        return null == parent ? "" : parent.optString(key);
    }

    public static String parseSourceFromLink(String link) {
        if (null == link) {
            return null;
        }

        final String withoutScheme = link.replaceFirst("https?://", "");
        // a link may carry no path at all; keep the host instead of failing on index -1
        final int pathStartIndex = withoutScheme.indexOf("/");
        return pathStartIndex < 0 ? withoutScheme : withoutScheme.substring(0, pathStartIndex);
    }

    @Nullable
    public static String obtainCoverImageFromNews(NewsEntity newsEntity,
                                                  @Nullable JSONObject itemJson,
                                                  Predicate<String> isCoverUrlAccessible) {
        String coverSrc = null;
        if (null != itemJson) {
            coverSrc = obtainImageSrcFromMediaContent(itemJson);

            if (StringValidator.isBlank(coverSrc)) {
                coverSrc = obtainImageSrcFromImageTag(itemJson);
            }

            if (StringValidator.isBlank(coverSrc)) {
                coverSrc = obtainImageSrcFromEnclosure(itemJson);
            }
        }

        if (StringValidator.isBlank(coverSrc)) {
            coverSrc = obtainImageSrcFromDescription(newsEntity);
        }

        if (!StringValidator.isBlank(coverSrc)) {
            final String normalizedCoverSrc = notZoomCoverImageByLink(coverSrc);
            if (!normalizedCoverSrc.equals(coverSrc) && !isCoverUrlAccessible.test(normalizedCoverSrc)) {
                return coverSrc;
            }
            coverSrc = normalizedCoverSrc;
        }

        return coverSrc;
    }

    private static String obtainImageSrcFromImageTag(JSONObject itemJson) {
        final String rawImageValue = itemJson.optString("image");
        if (!StringValidator.isBlank(rawImageValue)) {
            return rawImageValue;
        }
        return null;
    }

    @Nullable
    private static String obtainImageSrcFromEnclosure(JSONObject itemJson) {
        final Object enclosure = itemJson.opt("enclosure");
        if (enclosure instanceof JSONObject enclosureJson) {
            final String enclosureUrl = enclosureJson.optString("url");
            final String enclosureType = enclosureJson.optString("type");
            if (!StringValidator.isBlank(enclosureUrl) && enclosureType.startsWith("image")) {
                return enclosureUrl;
            }
        }
        return null;
    }

    @Nullable
    private static String obtainImageSrcFromMediaContent(JSONObject itemJson) {
        final JSONObject mediaContent = itemJson.optJSONObject("media:content");
        if (null != mediaContent) {
            final String rawCoverUrl = mediaContent.optString("url");
            if (!StringValidator.isBlank(rawCoverUrl)) {
                final String stripRawCoverUrl = rawCoverUrl.contains("?") ? rawCoverUrl.substring(0, rawCoverUrl.indexOf("?")) : rawCoverUrl;
                if (Arrays.stream(FileExtensionConstant.IMAGE_EXTS).anyMatch(stripRawCoverUrl::endsWith)) {
                    return rawCoverUrl;
                }
            }
        }
        return null;
    }

    private static String notZoomCoverImageByLink(String coverSrc) {
        return coverSrc.replaceAll("/zoom/\\d+[x_]\\d+/|/\\d+x\\d+/", "/")
                .replaceAll("/thumb_x\\d+x\\d+/", "/");
    }

    @Nullable
    private static String obtainImageSrcFromDescription(NewsEntity newsEntity) {
        final Pattern imgPattern = Pattern.compile("<img.+?src\\s*=\\s*['\"](.+?)['\"].*?>");
        final Matcher imgMatcher = imgPattern.matcher(newsEntity.getDescription());

        if (imgMatcher.find()) {
            return imgMatcher.group(1);
        }
        return null;
    }
}
