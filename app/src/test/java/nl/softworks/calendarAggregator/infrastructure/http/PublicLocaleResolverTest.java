package nl.softworks.calendarAggregator.infrastructure.http;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The language cookie: what it looks like, and how junk or a region tag is handled. */
class PublicLocaleResolverTest {

    private static final String BASE_URL = "https://where.shallwedance.org";

    private static String setCookie(String baseUrl, Locale locale) {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new PublicLocaleResolver(baseUrl).setLocale(new MockHttpServletRequest(), response, locale);
        return response.getHeader("Set-Cookie");
    }

    private static Locale resolve(String cookieValue) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("lang", cookieValue));
        return new PublicLocaleResolver(BASE_URL).resolveLocale(request);
    }

    @Test
    void overHttpsTheCookieIsSecureAndCrossSite() {
        String cookie = setCookie(BASE_URL, Locale.of("nl"));

        assertNotNull(cookie);
        assertTrue(cookie.contains("lang=nl"));
        assertTrue(cookie.contains("Secure"));
        assertTrue(cookie.contains("SameSite=None"));
    }

    @Test
    void overPlainHttpTheCookieIsNotSecureAndLax() {
        String cookie = setCookie("http://localhost:8080", Locale.of("nl"));

        assertNotNull(cookie);
        assertTrue(cookie.contains("lang=nl"));
        assertFalse(cookie.contains("Secure"));
        assertTrue(cookie.contains("SameSite=Lax"));
    }

    @Test
    void aJunkCookieFallsBackToEnglish() {
        assertEquals(Locale.ENGLISH, resolve("xx"));
        assertEquals(Locale.ENGLISH, resolve("123"));
        assertEquals(Locale.ENGLISH, resolve(""));
    }

    @Test
    void theDefaultLocaleIsEnglish() {
        assertEquals(Locale.ENGLISH, new PublicLocaleResolver(BASE_URL).resolveLocale(new MockHttpServletRequest()));
    }

    @Test
    void aRegionIsDroppedFromTheCookie() {
        Locale locale = resolve("nl-NL");

        assertEquals("nl", locale.getLanguage());
        assertEquals("", locale.getCountry());
    }

    @Test
    void aSupportedCookieIsHonoured() {
        assertEquals(Locale.of("de"), resolve("de"));
    }
}
