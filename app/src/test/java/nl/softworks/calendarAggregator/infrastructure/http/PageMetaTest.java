package nl.softworks.calendarAggregator.infrastructure.http;

import nl.softworks.calendarAggregator.CalendarAggregateApplication;
import nl.softworks.calendarAggregator.domain.entity.Settings;
import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;
import nl.softworks.calendarAggregator.domain.service.SiteText;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the head of a public page tells a search engine. Pure logic, no database: the calendar is the page,
 * every variant of it and the list view are not.
 */
class PageMetaTest {

    private static final String BASE_URL = "https://where.shallwedance.org";

    private static Settings settings(String disclaimer) {
        return new Settings()
                .title("Where Shall We Dance?")
                .subtitle("Ballroom and latin")
                .disclaimer(disclaimer);
    }

    // the head the controller builds for a page in a language, with or without a translation
    private static PageMeta meta(Settings settings, PageMeta.View view, boolean filtered, Locale locale, SettingsTranslation translation) {
        SiteText text = SiteText.of(settings, translation, locale, CalendarAggregateApplication.i18nMessageSource());
        String viewTitle = CalendarAggregateApplication.i18nMessageSource()
                .getMessage("pageMeta.title." + view.key(), new Object[]{text.subtitle()}, locale);
        return PageMeta.of(settings, text, viewTitle, BASE_URL, view, filtered);
    }

    private static PageMeta meta(Settings settings, PageMeta.View view, boolean filtered) {
        return meta(settings, view, filtered, Locale.ENGLISH, null);
    }

    @Test
    void theCalendarIsThePageThatMayBeIndexed() {
        PageMeta meta = meta(settings(""), PageMeta.View.CALENDAR, false);

        assertEquals("Where Shall We Dance? – Ballroom and latin dance calendar", meta.title());
        assertNull(meta.robots(), "a search engine may index the bare calendar");
        assertEquals(BASE_URL + "/", meta.canonicalUrl());
    }

    @Test
    void aFilteredCalendarIsAVariantThatMayNotBeIndexed() {
        PageMeta meta = meta(settings(""), PageMeta.View.CALENDAR, true);

        assertEquals("noindex, follow", meta.robots());
        // it still points at the calendar itself, so the variants do not compete
        assertEquals(BASE_URL + "/", meta.canonicalUrl());
    }

    @Test
    void theListViewIsTheSameAgendaInAnotherFormAndMayNotBeIndexed() {
        assertEquals("noindex, follow", meta(settings(""), PageMeta.View.LIST, false).robots());
    }

    @Test
    void theDescriptionIsTheSubtitlePlusTheDisclaimerCutToWhatASearchResultShows() {
        String disclaimer = "Always check if events actually take place, and at what time exactly, on the "
                + "respective websites. These dates are intended for easy planning, but may be outdated.";
        PageMeta meta = meta(settings(disclaimer), PageMeta.View.CALENDAR, false);

        assertTrue(meta.description().startsWith("Ballroom and latin. Always check"));
        assertTrue(meta.description().length() <= 156, "was: " + meta.description().length());
        assertTrue(meta.description().endsWith("…"));
    }

    @Test
    void aShortDescriptionIsKeptWhole() {
        PageMeta meta = meta(settings("Free dancing and courses."), PageMeta.View.CALENDAR, false);

        assertEquals("Ballroom and latin. Free dancing and courses.", meta.description());
    }

    @Test
    void theStructuredDataNamesTheSiteAndItsAddress() {
        String structuredData = meta(settings(""), PageMeta.View.CALENDAR, false).structuredData();

        assertTrue(structuredData.contains("\"@type\":\"WebSite\""));
        assertTrue(structuredData.contains("\"name\":\"Where Shall We Dance?\""));
        assertTrue(structuredData.contains("\"url\":\"" + BASE_URL + "/\""));
    }

    @Test
    void aSiteWithoutALogoHasNoOpenGraphImage() {
        assertNull(meta(settings(""), PageMeta.View.CALENDAR, false).ogImageUrl());

        Settings withLogo = settings("").logo(new byte[]{1, 2, 3});
        assertEquals(BASE_URL + "/logo", meta(withLogo, PageMeta.View.CALENDAR, false).ogImageUrl());
    }

    @Test
    void aSiteWithoutSettingsStillGetsAUsableHead() {
        PageMeta meta = meta(new Settings(), PageMeta.View.CALENDAR, false);

        assertTrue(meta.title().contains("Where Shall We Dance?"));
        assertFalse(meta.description().isBlank());
        assertEquals(BASE_URL + "/", meta.canonicalUrl());
        assertNotNull(meta.structuredData());
    }

    @Test
    void theDutchPageGetsDutchTexts() {
        SettingsTranslation translation = new SettingsTranslation()
                .locale("nl")
                .title("Waar zullen we dansen?")
                .subtitle("Ballroom en latin");
        PageMeta meta = meta(settings(""), PageMeta.View.CALENDAR, false, Locale.of("nl"), translation);

        assertEquals("Waar zullen we dansen? – Ballroom en latin dansagenda", meta.title());
        assertTrue(meta.description().startsWith("Ballroom en latin."));
        assertTrue(meta.structuredData().contains("\"name\":\"Waar zullen we dansen?\""));
        assertNull(meta.robots());
        assertEquals(BASE_URL + "/", meta.canonicalUrl());
    }
}
