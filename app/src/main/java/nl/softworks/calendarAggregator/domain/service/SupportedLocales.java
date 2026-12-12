package nl.softworks.calendarAggregator.domain.service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The languages the public pages are available in.
 * <p>
 * English is the default, so a request without a language, or with one the site does not speak, shows English.
 * Only the bare language is kept: {@code nl-NL} and {@code nl} both become {@code nl}.
 */
public final class SupportedLocales {

    public static final List<String> TAGS = List.of("en", "nl", "de");

    // a two letter language, optionally followed by a region
    private static final Pattern TAG_PATTERN = Pattern.compile("^[a-zA-Z]{2}([-_][a-zA-Z]{2})?$");

    private SupportedLocales() {
    }

    // @return the bare language of a tag, or empty when the tag is absent or not supported
    public static Optional<Locale> parse(String tag) {
        if (tag == null || tag.isBlank()) {
            return Optional.empty();
        }
        String trimmed = tag.trim();
        if (!TAG_PATTERN.matcher(trimmed).matches()) {
            return Optional.empty();
        }
        Locale locale = Locale.forLanguageTag(trimmed.replace('_', '-'));
        if (!TAGS.contains(locale.getLanguage())) {
            return Optional.empty();
        }
        return Optional.of(Locale.of(locale.getLanguage()));
    }

    // @return the bundle tag of a locale, English for null or unsupported locales
    public static String tag(Locale locale) {
        if (locale == null) {
            return "en";
        }
        String language = locale.getLanguage();
        return TAGS.contains(language) ? language : "en";
    }

    // English is the default: no locale, no language and English all show the English texts
    public static boolean isDefault(Locale locale) {
        return locale == null || locale.getLanguage().isEmpty() || "en".equals(locale.getLanguage());
    }

    // @return the supported locale for this locale, English when it is not supported
    public static Locale normalize(Locale locale) {
        return parse(tag(locale)).orElse(Locale.ENGLISH);
    }
}
