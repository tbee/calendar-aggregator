package nl.softworks.calendarAggregator.domain.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The languages the public pages speak, and what any other tag or locale falls back to. */
class SupportedLocalesTest {

    @Test
    void supportedTagsAreParsedToTheirBareLanguage() {
        assertEquals(Locale.of("nl"), SupportedLocales.parse("nl").orElseThrow());
        assertEquals(Locale.of("de"), SupportedLocales.parse("de-DE").orElseThrow());
        assertEquals(Locale.of("nl"), SupportedLocales.parse("nl_NL").orElseThrow());
        assertEquals(Locale.of("en"), SupportedLocales.parse("en-US").orElseThrow());
    }

    @Test
    void absentOrUnsupportedTagsAreNotAccepted() {
        assertTrue(SupportedLocales.parse(null).isEmpty());
        assertTrue(SupportedLocales.parse("  ").isEmpty());
        assertTrue(SupportedLocales.parse("fr").isEmpty());
        assertTrue(SupportedLocales.parse("dutch").isEmpty());
        assertTrue(SupportedLocales.parse("nl-NL-extra").isEmpty());
        assertTrue(SupportedLocales.parse("123").isEmpty());
    }

    @Test
    void anyLocaleMapsToASupportedTag() {
        assertEquals("nl", SupportedLocales.tag(Locale.of("nl")));
        assertEquals("nl", SupportedLocales.tag(Locale.of("nl", "BE")));
        assertEquals("de", SupportedLocales.tag(Locale.of("de")));
        assertEquals("en", SupportedLocales.tag(Locale.ENGLISH));
        assertEquals("en", SupportedLocales.tag(Locale.of("fr")));
        assertEquals("en", SupportedLocales.tag(null));
    }

    @Test
    void englishIsTheDefault() {
        assertTrue(SupportedLocales.isDefault(null));
        assertTrue(SupportedLocales.isDefault(Locale.ROOT));
        assertTrue(SupportedLocales.isDefault(Locale.ENGLISH));
        assertTrue(SupportedLocales.isDefault(Locale.of("en", "US")));
        assertFalse(SupportedLocales.isDefault(Locale.of("nl")));
    }

    @Test
    void normalizationFallsBackToEnglish() {
        assertEquals(Locale.of("nl"), SupportedLocales.normalize(Locale.of("nl", "BE")));
        assertEquals(Locale.ENGLISH, SupportedLocales.normalize(Locale.of("fr")));
        assertEquals(Locale.ENGLISH, SupportedLocales.normalize(null));
    }

    @Test
    void theSupportedTagsAreEnNlDe() {
        assertEquals(List.of("en", "nl", "de"), SupportedLocales.TAGS);
    }
}
