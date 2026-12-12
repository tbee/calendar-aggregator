package nl.softworks.calendarAggregator.domain.service;

import nl.softworks.calendarAggregator.CalendarAggregateApplication;
import nl.softworks.calendarAggregator.domain.entity.Settings;
import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The texts of a page: a translation wins, then the configured site, then the bundle. */
class SiteTextTest {

    private static final MessageSource MESSAGES = CalendarAggregateApplication.i18nMessageSource();

    private static Settings settings() {
        return new Settings()
                .title("Where Shall We Dance?")
                .subtitle("Ballroom and latin")
                .disclaimer("Check the websites.");
    }

    @Test
    void withoutATranslationTheConfiguredSiteIsUsed() {
        SiteText text = SiteText.of(settings(), null, Locale.ENGLISH, MESSAGES);

        assertEquals("Where Shall We Dance?", text.title());
        assertEquals("Ballroom and latin", text.subtitle());
        assertEquals("Check the websites.", text.disclaimer());
    }

    @Test
    void aTranslationWinsOverTheConfiguredSite() {
        SettingsTranslation translation = new SettingsTranslation()
                .locale("nl")
                .title("Waar zullen we dansen?")
                .subtitle("Ballroom en latin");

        SiteText text = SiteText.of(settings(), translation, Locale.of("nl"), MESSAGES);

        assertEquals("Waar zullen we dansen?", text.title());
        assertEquals("Ballroom en latin", text.subtitle());
        assertEquals("Check the websites.", text.disclaimer(), "an untranslated value falls back to the site");
    }

    @Test
    void anEmptyTranslationFallsBackToTheConfiguredSite() {
        SettingsTranslation translation = new SettingsTranslation()
                .locale("nl")
                .title("   ")
                .subtitle("");

        SiteText text = SiteText.of(settings(), translation, Locale.of("nl"), MESSAGES);

        assertEquals("Where Shall We Dance?", text.title());
        assertEquals("Ballroom and latin", text.subtitle());
    }

    @Test
    void whenEverythingIsEmptyTheBundleSuppliesTheHeader() {
        SiteText text = SiteText.of(new Settings(), null, Locale.ENGLISH, MESSAGES);

        assertEquals("Where Shall We Dance?", text.title());
        assertEquals("Ballroom and latin", text.subtitle());
        assertEquals("", text.disclaimer());
    }

    @Test
    void theDutchBundleIsUsedForTheFallbackHeader() {
        SiteText text = SiteText.of(new Settings(), null, Locale.of("nl"), MESSAGES);

        assertEquals("Ballroom en latin", text.subtitle());
    }

    @Test
    void aMissingSettingsObjectIsHandled() {
        SiteText text = SiteText.of(null, null, Locale.ENGLISH, MESSAGES);

        assertEquals("Where Shall We Dance?", text.title());
        assertEquals("Ballroom and latin", text.subtitle());
        assertEquals("", text.disclaimer());
    }
}
