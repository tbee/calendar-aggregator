package nl.softworks.calendarAggregator.infrastructure.http;

import nl.softworks.calendarAggregator.domain.entity.Label;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The query strings the pages build, and the names of the days. */
class CalendarControllerQueryTest {

    private static Label label(String name) {
        return new Label().name(name);
    }

    @Test
    void joinQuerySkipsEmptyParts() {
        assertEquals("", CalendarController.joinQuery());
        assertEquals("", CalendarController.joinQuery("", " "));
        assertEquals("?lang=nl", CalendarController.joinQuery("", "lang=nl"));
        assertEquals("?lat=1&lang=nl", CalendarController.joinQuery("lat=1", "lang=nl"));
        assertEquals("?lat=1&lon=2", CalendarController.joinQuery("lat=1", "lon=2"));
    }

    @Test
    void theFilterParametersAreUrlEncoded() {
        String query = CalendarController.filterQueryString(null, 1.5, 2.5, 10,
                List.of(label("Modern & Ballroom")), List.of(label("Tango Nuevo")), true);

        assertEquals("lat=1.5&lon=2.5&distance=10&labelInclude=Modern+%26+Ballroom&labelExclude=Tango+Nuevo&showHidden=true", query);
    }

    @Test
    void anEmptyFilterHasNoQueryString() {
        assertEquals("", CalendarController.filterQueryString(null, null, null, null, List.of(), List.of(), null));
    }

    @Test
    void theCountryIsDroppedFromTheLanguageOfThePage() {
        assertEquals("nl", PageLocale.of(Locale.of("nl", "BE")).tag());
        assertEquals("lang=nl", PageLocale.of(Locale.of("nl", "BE")).queryString());
    }

    @Test
    void englishAddsNothingToTheUrl() {
        PageLocale english = PageLocale.of(Locale.ENGLISH);

        assertTrue(english.isEnglish());
        assertEquals("", english.suffix());
        assertEquals("", english.ampSuffix());
    }

    @Test
    void anotherLanguageIsAddedToTheUrl() {
        PageLocale dutch = PageLocale.of(Locale.of("nl"));

        assertFalse(dutch.isEnglish());
        assertEquals("nl", dutch.tag());
        assertEquals("?lang=nl", dutch.suffix());
        assertEquals("&lang=nl", dutch.ampSuffix());
        assertEquals("?lang=de", PageLocale.of(Locale.of("de")).suffix());
    }

    @Test
    void onlyAFilterParameterMakesThePageAVariant() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertFalse(CalendarController.hasNonLocaleParameters(request), "a bare calendar is the page itself");

        request.addParameter("lang", "nl");
        assertFalse(CalendarController.hasNonLocaleParameters(request), "the language does not make a variant");

        request.addParameter("lat", "51.9");
        assertTrue(CalendarController.hasNonLocaleParameters(request));
    }

    @Test
    void theWeekdaysAreCapitalisedInTheLanguageOfThePage() {
        assertEquals("Maandag", CalendarController.weekdayNames(Locale.of("nl")).get(0));
        assertEquals("Monday", CalendarController.weekdayNames(Locale.ENGLISH).get(0));
        assertEquals("Montag", CalendarController.weekdayNames(Locale.of("de")).get(0));
        assertEquals(7, CalendarController.weekdayNames(Locale.of("nl")).size());
    }
}
