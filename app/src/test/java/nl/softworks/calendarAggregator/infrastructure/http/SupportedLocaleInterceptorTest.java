package nl.softworks.calendarAggregator.infrastructure.http;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.LocaleContextResolver;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

/**
 * The {@code lang} parameter switches the language before the page renders, writes the cookie, and does nothing
 * for a parameter the site does not speak.
 */
class SupportedLocaleInterceptorTest {

    // plain http, so the cookie is SameSite=Lax; see PublicLocaleResolverTest for the https variant
    private static final String BASE_URL = "http://localhost:8080";

    @RestController
    static class StubController {
        @GetMapping("/stub")
        String locale(HttpServletRequest request) {
            return RequestContextUtils.getLocale(request).toLanguageTag() + "|"
                    + LocaleContextHolder.getLocale().toLanguageTag();
        }
    }

    private static MockMvc mockMvc() {
        PublicLocaleResolver localeResolver = new PublicLocaleResolver(BASE_URL);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StubController())
                .setLocaleResolver(localeResolver)
                .addInterceptors(new SupportedLocaleInterceptor(localeResolver))
                .build();
        return mockMvc;
    }

    @Test
    void theParameterAppliesTheLocaleAndWritesTheCookie() throws Exception {
        mockMvc().perform(get("/stub").param("lang", "nl"))
                .andExpect(content().string("nl|nl"))
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("lang=nl"),
                        org.hamcrest.Matchers.containsString("SameSite=Lax"))));
    }

    @Test
    void withoutTheParameterNothingChanges() throws Exception {
        mockMvc().perform(get("/stub"))
                .andExpect(content().string("en|en"))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void theInterceptorSetsTheLocaleForASupportedParameter() {
        LocaleContextResolver resolver = mock(LocaleContextResolver.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("lang", "de");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(new SupportedLocaleInterceptor(resolver).preHandle(request, response, new Object()));

        verify(resolver).setLocale(request, response, Locale.of("de"));
    }

    @Test
    void theInterceptorIgnoresAnUnsupportedParameter() {
        LocaleContextResolver resolver = mock(LocaleContextResolver.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("lang", "xx");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(new SupportedLocaleInterceptor(resolver).preHandle(request, response, new Object()));

        verify(resolver, never()).setLocale(any(), any(), any());
    }
}
