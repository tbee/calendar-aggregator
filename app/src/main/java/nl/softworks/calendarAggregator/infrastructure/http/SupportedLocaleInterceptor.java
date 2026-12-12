package nl.softworks.calendarAggregator.infrastructure.http;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import nl.softworks.calendarAggregator.domain.service.SupportedLocales;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.LocaleContextResolver;

/**
 * Applies the {@code lang} parameter of a request before the controller runs, so a visitor can switch language
 * with a plain link.
 */
public class SupportedLocaleInterceptor implements HandlerInterceptor {

    private final LocaleContextResolver localeResolver;

    public SupportedLocaleInterceptor(LocaleContextResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        SupportedLocales.parse(request.getParameter("lang"))
                .ifPresent(locale -> localeResolver.setLocale(request, response, locale));
        // setLocale writes the lang cookie, so the next request remembers the choice.
        // setLocale overwrites the request attribute the lazy locale context reads, so the handler and the view
        // already see the resolved locale in this same request; nothing else is needed.
        return true;
    }
}
