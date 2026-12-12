package nl.softworks.calendarAggregator.infrastructure.http;

import nl.softworks.calendarAggregator.CalendarAggregateApplication;
import nl.softworks.calendarAggregator.domain.entity.Settings;
import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;
import nl.softworks.calendarAggregator.domain.service.SiteText;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.util.HtmlUtils;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two public pages as HTML: one head, one body, a head a search engine can read, and the texts in the
 * language of the request.
 * <p>
 * This is the regression test for the layout bug the pages had: month.html and list.html passed their own
 * {@code <head>} and {@code <body>} into the layout, which inserted them inside its own, so the served document
 * had two of each. The engine renders the same templates the application resolves, straight from the classpath.
 */
class PublicPageHtmlTest {

    private static final String BASE_URL = "https://where.shallwedance.org";
    private static final MessageSource MESSAGES = CalendarAggregateApplication.i18nMessageSource();

    private static SpringTemplateEngine templateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCacheable(false);
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        engine.setTemplateEngineMessageSource(MESSAGES);
        return engine;
    }

    private static Settings settings() {
        return new Settings()
                .title("Where Shall We Dance?")
                .subtitle("Ballroom and latin")
                .disclaimer("Always check if events actually take place on the respective websites.");
    }

    private static Context context(PageMeta.View view, boolean filtered, String filterQueryString) {
        return context(view, filtered, filterQueryString, Locale.ENGLISH, null);
    }

    /**
     * The model the controller builds, with no events and no labels: enough to render the whole document.
     *
     * @param filterQueryString the filter parameters without the question mark, like the controller builds them
     */
    private static Context context(PageMeta.View view, boolean filtered, String filterQueryString,
                                   Locale locale, SettingsTranslation translation) {
        Settings settings = settings();
        SiteText text = SiteText.of(settings, translation, locale, MESSAGES);
        PageLocale pageLocale = PageLocale.of(locale);
        String filterQuerySuffix = CalendarController.joinQuery(filterQueryString, pageLocale.queryString());
        String filterQuerySuffixWithoutLang = CalendarController.joinQuery(filterQueryString);
        String viewTitle = MESSAGES.getMessage("pageMeta.title." + view.key(), new Object[]{text.subtitle()}, locale);

        LocalDate start = LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue());
        List<LocalDate> dates = start.datesUntil(start.plusWeeks(6)).toList();
        List<List<LocalDate>> weeks = new java.util.ArrayList<>();
        for (int i = 0; i < dates.size(); i += 7) {
            weeks.add(dates.subList(i, Math.min(i + 7, dates.size())));
        }
        Map<LocalDate, List<Object>> dateToEvents = dates.stream().collect(Collectors.toMap(date -> date, date -> List.of()));

        Context context = new Context();
        context.setLocale(locale);
        context.setVariable("settings", settings);
        context.setVariable("text", text);
        context.setVariable("pageLocale", pageLocale);
        context.setVariable("pageMeta", PageMeta.of(settings, text, viewTitle, BASE_URL, view, filtered));
        context.setVariable("baseUrl", BASE_URL);
        context.setVariable("filterQuerySuffix", filterQuerySuffix);
        context.setVariable("filterQuerySuffixWithoutLang", filterQuerySuffixWithoutLang);
        context.setVariable("listLinkHtml", HtmlUtils.htmlEscape(BASE_URL + "/list" + filterQuerySuffix));
        context.setVariable("calendarLinkHtml", HtmlUtils.htmlEscape(BASE_URL + "/" + filterQuerySuffix));
        context.setVariable("icalLinkHtml", HtmlUtils.htmlEscape(BASE_URL + "/ical" + filterQuerySuffixWithoutLang));
        context.setVariable("request", new MockHttpServletRequest());
        context.setVariable("labels", List.of());
        context.setVariable("labelsInclude", List.of());
        context.setVariable("labelsExclude", List.of());
        context.setVariable("labelGroups", List.of());
        context.setVariable("dateToEvents", dateToEvents);
        context.setVariable("weekOfDates", weeks);
        context.setVariable("weekdayNames", CalendarController.weekdayNames(locale));
        context.setVariable("eventToText", new HashMap<>());
        context.setVariable("eventToTooltip", new HashMap<>());
        context.setVariable("eventToWhen", new HashMap<>());
        context.setVariable("eventToWhat", new HashMap<>());
        context.setVariable("eventToLabels", new HashMap<>());
        context.setVariable("mmmdd", DisplayFormats.monthDay(MESSAGES, locale));
        context.setVariable("hhmm", DisplayFormats.time(MESSAGES, locale));
        context.setVariable("today", LocalDate.now());
        context.setVariable("startOfMonth", LocalDate.now().withDayOfMonth(1));
        context.setVariable("numberOfWeeks", 6);
        return context;
    }

    private static String render(String template, Context context) {
        return templateEngine().process(template, context);
    }

    private static int count(String html, String needle) {
        return html.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    @Test
    void theCalendarIsOneValidDocument() {
        String html = render("month", context(PageMeta.View.CALENDAR, false, ""));

        // the layout bug: exactly one head and one body, wherever the page's own fragments end up
        assertEquals(1, count(html, "<head>"), "one <head>");
        assertEquals(1, count(html, "</head>"), "one </head>");
        assertEquals(1, count(html, "<body"), "one <body>");
        assertEquals(1, count(html, "</body>"), "one </body>");
    }

    @Test
    void theCalendarCarriesTheHeadASearchEngineNeeds() {
        String html = render("month", context(PageMeta.View.CALENDAR, false, ""));

        assertTrue(html.contains("<meta charset=\"utf-8\">"));
        assertTrue(html.contains("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"));
        assertTrue(html.contains("<title>Where Shall We Dance? – Ballroom and latin dance calendar</title>"));
        assertTrue(html.contains("<meta name=\"description\" content=\"Ballroom and latin. Always check"));
        assertTrue(html.contains("<link rel=\"canonical\" href=\"" + BASE_URL + "/\">"));
        assertTrue(html.contains("<meta property=\"og:url\" content=\"" + BASE_URL + "/\">"));
        assertTrue(html.contains("<link rel=\"alternate\" type=\"text/calendar\" href=\"" + BASE_URL + "/ical\">"));
        assertTrue(html.contains("\"@type\":\"WebSite\""));
        // the bare calendar may be indexed
        assertFalse(html.contains("name=\"robots\""));
    }

    @Test
    void aFilteredCalendarIsNoIndexedAndKeepsTheFilterInItsLinks() {
        String html = render("month", context(PageMeta.View.CALENDAR, true, "lat=52.3676&lon=4.9041"));

        assertTrue(html.contains("<meta name=\"robots\" content=\"noindex, follow\">"));
        // the canonical still points at the calendar itself, so the variant does not compete
        assertTrue(html.contains("<link rel=\"canonical\" href=\"" + BASE_URL + "/\">"));
        assertTrue(html.contains("href=\"" + BASE_URL + "/list?lat=52.3676&amp;lon=4.9041\""));
        // the calendar keeps its own filters too, and without doubling the question mark
        assertTrue(html.contains("href=\"" + BASE_URL + "/?lat=52.3676&amp;lon=4.9041\""));
        assertFalse(html.contains("/??"));
    }

    @Test
    void withoutFiltersEveryInternalLinkIsClean() {
        String html = render("month", context(PageMeta.View.CALENDAR, false, ""));

        assertTrue(html.contains("href=\"" + BASE_URL + "/list\""), "the list is linked without a query string");
        assertTrue(html.contains("href=\"" + BASE_URL + "/\""), "the calendar is linked without a query string");
        assertFalse(html.contains("/list?"));
        assertFalse(html.contains("/ical?"));
    }

    /** The icon is either made from the logo or the one that ships with the application, so the head always names it. */
    @Test
    void thePageNamesTheIcon() {
        String html = render("month", context(PageMeta.View.CALENDAR, false, ""));
        assertTrue(html.contains("<link rel=\"icon\" type=\"image/x-icon\" href=\"/favicon.ico\">"), "no logo");

        Context context = context(PageMeta.View.CALENDAR, false, "");
        context.setVariable("settings", settings().logo(new byte[]{1, 2, 3}).logoMimetype("image/png"));
        assertTrue(render("month", context).contains("<link rel=\"icon\" type=\"image/x-icon\" href=\"/favicon.ico\">"), "with a logo");
    }

    @Test
    void theListIsOneDocumentAndIsNoIndexed() {
        String html = render("list", context(PageMeta.View.LIST, false, ""));

        assertEquals(1, count(html, "<head>"));
        assertEquals(1, count(html, "<body"));
        assertTrue(html.contains("<title>Where Shall We Dance? – Ballroom and latin dance events</title>"));
        assertTrue(html.contains("<meta name=\"robots\" content=\"noindex, follow\">"));
        assertTrue(html.contains(">When<"));
        assertTrue(html.contains(">What<"));
        assertTrue(html.contains(">Where<"));
    }

    @Test
    void theDutchPageIsInDutch() {
        SettingsTranslation translation = new SettingsTranslation()
                .locale("nl")
                .title("Waar zullen we dansen?")
                .subtitle("Ballroom en latin")
                .disclaimer("Controleer de websites.");
        String html = render("month", context(PageMeta.View.CALENDAR, false, "", Locale.of("nl"), translation));

        assertTrue(html.contains("<html lang=\"nl\""));
        assertTrue(html.contains("<title>Waar zullen we dansen? – Ballroom en latin dansagenda</title>"));
        assertTrue(html.contains(">Maandag<"));
        assertTrue(html.contains(">Breedtegraad<"));
        assertTrue(html.contains("value=\"Toepassen\""));
        assertTrue(html.contains("href=\"https://www.google.com/maps/\""), "the distance explanation links to Google Maps");
        assertFalse(html.contains("??"));
    }

    @Test
    void theGermanPageIsInGerman() {
        SettingsTranslation translation = new SettingsTranslation()
                .locale("de")
                .title("Wo tanzen wir?")
                .subtitle("Standard und Latein")
                .disclaimer("Prüfen Sie die Websites.");
        String html = render("month", context(PageMeta.View.CALENDAR, false, "", Locale.of("de"), translation));

        assertTrue(html.contains("<html lang=\"de\""));
        assertTrue(html.contains("<title>Wo tanzen wir? – Tanzkalender für Standard und Latein</title>"));
        assertTrue(html.contains(">Montag<"));
        assertTrue(html.contains(">Breitengrad<"));
        assertTrue(html.contains("value=\"Anwenden\""));
        assertFalse(html.contains("??"));
    }

    @Test
    void theDutchListHasDutchHeaders() {
        String html = render("list", context(PageMeta.View.LIST, false, "", Locale.of("nl"), null));

        assertTrue(html.contains(">Wanneer<"));
        assertTrue(html.contains(">Wat<"));
        assertTrue(html.contains(">Waar<"));
    }
}
