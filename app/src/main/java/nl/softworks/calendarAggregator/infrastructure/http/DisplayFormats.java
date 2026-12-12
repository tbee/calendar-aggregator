package nl.softworks.calendarAggregator.infrastructure.http;

import org.springframework.context.MessageSource;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The date and time notations of a page come from the message bundle, so every language writes them the way its
 * readers expect (and, for English and Dutch, with non-breaking hyphens inside the date).
 */
public final class DisplayFormats {

    private DisplayFormats() {
    }

    public static DateTimeFormatter of(MessageSource messageSource, String key, Locale locale) {
        return DateTimeFormatter.ofPattern(messageSource.getMessage(key, null, locale), locale);
    }

    public static DateTimeFormatter dateTime(MessageSource messageSource, Locale locale) {
        return of(messageSource, "format.dateTime", locale);
    }

    public static DateTimeFormatter monthDay(MessageSource messageSource, Locale locale) {
        return of(messageSource, "format.monthDay", locale);
    }

    public static DateTimeFormatter time(MessageSource messageSource, Locale locale) {
        return of(messageSource, "format.time", locale);
    }
}
