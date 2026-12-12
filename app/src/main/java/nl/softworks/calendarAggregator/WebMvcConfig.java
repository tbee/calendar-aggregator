package nl.softworks.calendarAggregator;

import nl.softworks.calendarAggregator.infrastructure.http.SupportedLocaleInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleContextResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * https://www.baeldung.com/spring-boot-internationalization
 * By default, a Spring Boot application will look for message files containing internationalization keys and values in the src/main/resources folder.
 * The file for the default locale will have the name messages.properties, and files for each locale will be named messages_XX.properties, where XX is the locale code.
 * The keys for the values that will be localized have to be the same in every file, with values appropriate to the language they correspond to.
 * <p>
 * The locale of a public page is resolved in this order: the {@code lang} parameter of the request, the
 * {@code lang} cookie of the visitor, and English.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final LocaleContextResolver localeResolver;

    public WebMvcConfig(LocaleContextResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    /*
     * To be able to specify a locale for an HTTP Request. (lang=)
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SupportedLocaleInterceptor(localeResolver));
    }
}
