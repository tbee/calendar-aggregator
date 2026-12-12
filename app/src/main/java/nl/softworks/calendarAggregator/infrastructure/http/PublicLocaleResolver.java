package nl.softworks.calendarAggregator.infrastructure.http;

import nl.softworks.calendarAggregator.domain.service.SupportedLocales;
import org.springframework.lang.Nullable;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;

import java.util.Locale;

/**
 * Remembers the language a visitor picked in a cookie, restricted to the languages the site speaks.
 * <p>
 * The cookie is {@code lang}, the same name as the request parameter that sets it (see
 * {@link SupportedLocaleInterceptor}). English is the default, also for a cookie with a value the site does not
 * support.
 */
public class PublicLocaleResolver extends CookieLocaleResolver {

    public PublicLocaleResolver(String baseUrl) {
        super("lang");
        setDefaultLocale(Locale.ENGLISH);
        setRejectInvalidCookies(false);
        // A cookie on https is cross-site (admin and public host differ) and then needs Secure and SameSite=None;
        // plain http refuses SameSite=None, so it gets the ordinary SameSite=Lax.
        boolean secure = baseUrl != null && baseUrl.regionMatches(true, 0, "https", 0, "https".length());
        setCookieSecure(secure);
        setCookieSameSite(secure ? "None" : "Lax");
    }

    // a value the site does not speak is treated as absent, so the default locale applies
    @Override
    @Nullable
    protected Locale parseLocaleValue(String cookieValue) {
        return SupportedLocales.parse(cookieValue).orElse(null);
    }
}
