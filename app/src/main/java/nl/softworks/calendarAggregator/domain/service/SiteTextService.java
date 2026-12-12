package nl.softworks.calendarAggregator.domain.service;

import nl.softworks.calendarAggregator.domain.entity.Settings;
import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;
import nl.softworks.calendarAggregator.domain.interfaces.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Looks up the texts of the public pages in the language of the request.
 * <p>
 * English uses the configured {@link Settings} values directly; the other languages read the translation of that
 * locale, if one exists.
 */
@Service
public class SiteTextService {

    @Autowired
    private MessageSource messageSource;

    public SiteText forLocale(Settings settings, Locale locale) {
        if (SupportedLocales.isDefault(locale)) {
            return SiteText.of(settings, null, Locale.ENGLISH, messageSource);
        }
        SettingsTranslation translation = R.settingsTranslation()
                .findByLocale(SupportedLocales.tag(locale))
                .orElse(null);
        return SiteText.of(settings, translation, locale, messageSource);
    }
}
