package nl.softworks.calendarAggregator;

import nl.softworks.calendarAggregator.infrastructure.http.PublicLocaleResolver;
import nl.softworks.calendarAggregator.infrastructure.http.SupportedLocaleInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One interceptor applies the language; the locale resolver and the message source live where they are used. */
class WebMvcConfigTest {

    private static final String BASE_URL = "https://where.shallwedance.org";

    private static List<Object> interceptors() {
        // getInterceptors() is protected, so the registry is opened up for the test
        var registry = new InterceptorRegistry() {
            List<Object> all() {
                return getInterceptors();
            }
        };
        new WebMvcConfig(new PublicLocaleResolver(BASE_URL)).addInterceptors(registry);
        return registry.all();
    }

    @Test
    void exactlyOneInterceptorAppliesTheLanguageParameter() {
        List<Object> interceptors = interceptors();

        assertEquals(1, interceptors.stream().filter(SupportedLocaleInterceptor.class::isInstance).count());
        assertTrue(interceptors.stream().noneMatch(LocaleChangeInterceptor.class::isInstance),
                "the built-in interceptor is replaced by our own");
    }

    @Test
    void theLocaleResolverIsThePublicOne() {
        assertInstanceOf(PublicLocaleResolver.class, new CalendarAggregateApplication().localeResolver(BASE_URL));
    }

    @Test
    void theMessageSourceIsNotDeclaredTwice() {
        // a second message source here would silently win from the one in the application class
        assertTrue(Arrays.stream(WebMvcConfig.class.getDeclaredMethods())
                .noneMatch(method -> MessageSource.class.isAssignableFrom(method.getReturnType())));
    }
}
