package nl.softworks.calendarAggregator.infrastructure.http;

import nl.softworks.calendarAggregator.domain.service.SupportedLocales;

import java.util.Locale;

/**
 * The language of the page as the url carries it: English needs nothing, the other languages add
 * {@code lang=nl} or {@code lang=de}.
 */
public record PageLocale(String tag, String queryString) {

    public static PageLocale of(Locale locale) {
        String tag = SupportedLocales.tag(locale);
        return new PageLocale(tag, "en".equals(tag) ? "" : "lang=" + tag);
    }

    public boolean isEnglish() {
        return queryString.isEmpty();
    }

    // for a link that has no query string yet
    public String suffix() {
        return queryString.isEmpty() ? "" : "?" + queryString;
    }

    // for a link that already has a query string
    public String ampSuffix() {
        return queryString.isEmpty() ? "" : "&" + queryString;
    }
}
