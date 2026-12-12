package nl.softworks.calendarAggregator.domain.service;

import nl.softworks.calendarAggregator.domain.entity.Settings;
import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;
import org.springframework.context.MessageSource;

import java.util.Locale;

/**
 * The texts of a public page: the title, the subtitle and the disclaimer.
 * <p>
 * A translation wins over the configured English value of {@link Settings}, and when both are blank a message
 * bundle value takes over, so the header is never empty.
 */
public record SiteText(String title, String subtitle, String disclaimer) {

    public static SiteText of(Settings settings, SettingsTranslation translation, Locale locale, MessageSource messageSource) {
        String title = firstNonBlank(translation == null ? null : translation.title(),
                settings == null ? null : settings.title());
        String subtitle = firstNonBlank(translation == null ? null : translation.subtitle(),
                settings == null ? null : settings.subtitle());
        String disclaimer = firstNonBlank(translation == null ? null : translation.disclaimer(),
                settings == null ? null : settings.disclaimer());
        return new SiteText(
                title == null ? messageSource.getMessage("settings.fallback.title", null, locale) : title,
                subtitle == null ? messageSource.getMessage("settings.fallback.subtitle", null, locale) : subtitle,
                disclaimer == null ? "" : disclaimer);
    }

    // @return the first value that actually has text, or null when neither has
    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
    }
}
