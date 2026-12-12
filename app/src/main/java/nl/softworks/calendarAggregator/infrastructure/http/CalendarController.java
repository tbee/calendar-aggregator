package nl.softworks.calendarAggregator.infrastructure.http;

import com.google.common.collect.Lists;
import jakarta.servlet.http.HttpServletRequest;
import nl.softworks.calendarAggregator.domain.entity.CalendarEvent;
import nl.softworks.calendarAggregator.domain.entity.Label;
import nl.softworks.calendarAggregator.domain.entity.Settings;
import nl.softworks.calendarAggregator.domain.interfaces.R;
import nl.softworks.calendarAggregator.domain.service.SiteText;
import nl.softworks.calendarAggregator.domain.service.SiteTextService;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.env.Environment;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Controller
public class CalendarController {
    private static final Logger LOGGER = LoggerFactory.getLogger(CalendarController.class);

    private static int EARTH_RADIUS = 6371;

    // Environment variables have higher priority than most application files, but lower than command-line arguments or system properties (in recent versions).
    //    Replace dots (.) with underscores (_).
    //    Remove dashes (-).
    //    Convert to uppercase.
    // So:
    // - baseUrl -> BASEURL
    @Autowired
    private Environment environment;

    @Autowired
    private MessageSource messageSource;

    @Autowired
    private SiteTextService siteTextService;

    private void prepareTemplate(Model model, HttpServletRequest request, PageMeta.View view, Long locationId,
                                 Double lat, Double lon, Integer distance,
                                 List<Label> labelInclude, List<Label> labelExclude,
                                 Boolean showHidden) {
        Settings settings = Settings.get();
        String baseUrl = baseUrl();
        Locale locale = LocaleContextHolder.getLocale();
        SiteText text = siteTextService.forLocale(settings, locale);
        PageLocale pageLocale = PageLocale.of(locale);
        model.addAttribute("settings", settings);
        model.addAttribute("baseUrl", baseUrl);
        model.addAttribute("request", request);
        model.addAttribute("text", text);
        model.addAttribute("pageLocale", pageLocale);
        model.addAttribute("lat", lat);
        model.addAttribute("lon", lon);
        model.addAttribute("distance", distance);
        model.addAttribute("labels", R.label().findAllByOrderBySeqnrAscEager());
        model.addAttribute("labelsInclude", labelInclude);
        model.addAttribute("labelsExclude", labelExclude);

        // Only the parameters the visitor actually set: an empty filter must not put a query string on every
        // link, because the pages without one are the addresses that may be indexed.
        String filterQueryString = filterQueryString(locationId, lat, lon, distance, labelInclude, labelExclude, showHidden);
        String filterQuerySuffix = joinQuery(filterQueryString, pageLocale.queryString());
        String filterQuerySuffixWithoutLang = joinQuery(filterQueryString);
        model.addAttribute("filterQuerySuffix", filterQuerySuffix);
        model.addAttribute("filterQuerySuffixWithoutLang", filterQuerySuffixWithoutLang);

        // The messages with a link do not escape their argument, so the urls are escaped here.
        model.addAttribute("listLinkHtml", HtmlUtils.htmlEscape(baseUrl + "/list" + filterQuerySuffix));
        model.addAttribute("calendarLinkHtml", HtmlUtils.htmlEscape(baseUrl + "/" + filterQuerySuffix));
        model.addAttribute("icalLinkHtml", HtmlUtils.htmlEscape(baseUrl + "/ical" + filterQuerySuffixWithoutLang));

        // The bare calendar is the page; a parameter makes a variant of it, which a search engine must not
        // index (the canonical in the page points back at the calendar itself). The language parameter does not
        // make a variant: all languages are the same page.
        String viewTitle = messageSource.getMessage("pageMeta.title." + view.key(), new Object[]{text.subtitle()}, locale);
        model.addAttribute("pageMeta", PageMeta.of(settings, text, viewTitle, baseUrl, view, hasNonLocaleParameters(request)));
    }

    // @return the query string of the parameters that actually have a value, without the question mark
    static String filterQueryString(Long locationId, Double lat, Double lon, Integer distance,
                                    List<Label> labelInclude, List<Label> labelExclude, Boolean showHidden) {
        List<String> parameters = new ArrayList<>();
        if (locationId != null) {
            parameters.add("locationId=" + locationId);
        }
        if (lat != null) {
            parameters.add("lat=" + lat);
        }
        if (lon != null) {
            parameters.add("lon=" + lon);
        }
        if (distance != null) {
            parameters.add("distance=" + distance);
        }
        labelInclude.forEach(l -> parameters.add("labelInclude=" + URLEncoder.encode(l.name(), StandardCharsets.UTF_8)));
        labelExclude.forEach(l -> parameters.add("labelExclude=" + URLEncoder.encode(l.name(), StandardCharsets.UTF_8)));
        if (showHidden != null) {
            parameters.add("showHidden=" + showHidden);
        }
        return String.join("&", parameters);
    }

    // @return the parts as one query string with a question mark, or an empty string when all parts are empty
    static String joinQuery(String... parts) {
        String query = Arrays.stream(parts)
                .filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining("&"));
        return query.isEmpty() ? "" : "?" + query;
    }

    // @return whether the request carries a parameter other than the language, which makes the page a variant
    static boolean hasNonLocaleParameters(HttpServletRequest request) {
        return Collections.list(request.getParameterNames()).stream()
                .anyMatch(name -> !"lang".equals(name));
    }

    // example http://localhost:8080/list
    @RequestMapping(value = {"/list", "/pub/html"}, produces = {"text/html"})
    public String list(Model model, HttpServletRequest request,
                       @RequestParam(defaultValue = "") Long locationId,
                       @RequestParam(defaultValue = "") Double lat,
                       @RequestParam(defaultValue = "") Double lon,
                       @RequestParam(defaultValue = "") Integer distance,
                       @RequestParam(required = false) Boolean showHidden,
                       @RequestParam(defaultValue = "", name = "labelInclude") List<String> labelNamesInclude,
                       @RequestParam(defaultValue = "", name = "labelExclude") List<String> labelNamesExclude) {

        final ZoneId viewZoneId = ZoneId.of("Europe/Amsterdam"); // TODO: can the browser tell us this? Show the timezone in the page.
        model.addAttribute("viewZoneId", viewZoneId);

        List<Label> labelsInclude = labelsNameToEntities(labelNamesInclude);
        List<Label> labelsExclude = labelsNameToEntities(labelNamesExclude);
        prepareTemplate(model, request, PageMeta.View.LIST, locationId, lat, lon, distance, labelsInclude, labelsExclude, showHidden);

        // Collect events
        LocalDateTime threshold = LocalDateTime.now();
        List<CalendarEvent> events = R.calendarEvent().findAllEager().stream()
                .filter(ce -> ce.endDateTimeInZone(viewZoneId).isAfter(threshold))
                .filter(ce -> showHidden != null && showHidden || !ce.calendarSource().hidden())
                .filter(ce -> filterEventOnLocation(ce, locationId))
                .filter(ce -> filterEventOnDistance(ce, lat, lon, distance))
                .filter(ce -> filterEventOnLabels(ce, labelsInclude, labelsExclude))
                .toList();

        // List
        Map<LocalDate, List<CalendarEvent>> dateToEvents = events.stream()
                .collect(Collectors.groupingBy(ce -> ce.startDateTimeInZone(viewZoneId).toLocalDate()));
        model.addAttribute("dateToEvents", dateToEvents);
        model.addAttribute("eventStartDateTimeComparator", Comparator.comparing((CalendarEvent e) -> e.startDateTimeInZone(viewZoneId)));

        // When
        // Use non-breaking hyphens inside the date so the first column can only wrap at spaces,
        // not in the middle of the date notation.
        Locale locale = LocaleContextHolder.getLocale();
        DateTimeFormatter dateTimeFormatter = DisplayFormats.dateTime(messageSource, locale);
        DateTimeFormatter timeFormatter = DisplayFormats.time(messageSource, locale);
        Map<CalendarEvent, String> eventToWhen = events.stream()
                .map(event -> Pair.of(event,
                        dateTimeFormatter.format(event.startDateTimeInZone(viewZoneId))
                                + " - "
                                + (event.startDateTimeInZone(viewZoneId).toLocalDate().equals(event.endDateTimeInZone(viewZoneId).toLocalDate()) ? timeFormatter : dateTimeFormatter).format(event.endDateTimeInZone(viewZoneId))))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
        model.addAttribute("eventToWhen", eventToWhen);

        // What
        Map<CalendarEvent, String> eventToWhat = events.stream()
                .map(event -> Pair.of(event, event.calendarSource().calendarLocation().name() + (event.subject().isBlank() ? "" : " - " + event.subject())))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
        model.addAttribute("eventToWhat", eventToWhat);

        // labels
        Map<CalendarEvent, List<Label>> eventToLabels = events.stream()
                .map(ce -> Pair.of(ce, ce.labels()))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
        model.addAttribute("eventToLabels", eventToLabels);
        model.addAttribute("labelGroups", R.labelGroup().findAllByOrderByNameAsc());

        return "list";
    }

    // example http://localhost:8080/month
    @RequestMapping(value = {"/", "/month", "/htmlmonth"}, produces = {"text/html"})
    public String month(Model model, HttpServletRequest request,
                        @RequestParam(defaultValue = "") Long locationId,
                        @RequestParam(defaultValue = "") Double lat,
                        @RequestParam(defaultValue = "") Double lon,
                        @RequestParam(defaultValue = "") Integer distance,
                        @RequestParam(required = false) Boolean showHidden,
                        @RequestParam(defaultValue = "", name = "labelInclude") List<String> labelNamesInclude,
                        @RequestParam(defaultValue = "", name = "labelExclude") List<String> labelNamesExclude,
                        @RequestParam(defaultValue = "0") Integer numberOfWeeks) {

        final ZoneId viewZoneId = ZoneId.of("Europe/Amsterdam"); // TODO: can the browser tell us this? Show the timezone in the page.
        model.addAttribute("viewZoneId", viewZoneId);

        List<Label> labelsInclude = labelsNameToEntities(labelNamesInclude);
        List<Label> labelsExclude = labelsNameToEntities(labelNamesExclude);
        prepareTemplate(model, request, PageMeta.View.CALENDAR, locationId, lat, lon, distance, labelsInclude, labelsExclude, showHidden);
        Locale locale = LocaleContextHolder.getLocale();
        DateTimeFormatter mmmdd = DisplayFormats.monthDay(messageSource, locale);
        DateTimeFormatter hhmm = DisplayFormats.time(messageSource, locale);
        model.addAttribute("mmmdd", mmmdd);
        model.addAttribute("hhmm", hhmm);
        model.addAttribute("weekdayNames", weekdayNames(locale));

        // Default parameter values
        if (numberOfWeeks == null || numberOfWeeks == 0) {
            numberOfWeeks = 6;
        }
        model.addAttribute("numberOfWeeks", numberOfWeeks);

        // start at monday
        LocalDate now = LocalDate.now();
        model.addAttribute("today", now);
        model.addAttribute("startOfMonth", now.withDayOfMonth(1));
        LocalDate renderStart = now.minusDays(now.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue());
        LocalDate renderEnd = renderStart.plusDays((numberOfWeeks * 7L) - 1L);

        // Split into weeks
        List<LocalDate> toBeRenderedDates = renderStart.datesUntil(renderEnd.plusDays(1)).toList();
        List<List<LocalDate>> weeksOfDates = Lists.partition(toBeRenderedDates, 7);
        model.addAttribute("weekOfDates", weeksOfDates);

        // Collect events
        LocalDateTime threshold = LocalDateTime.now();
        List<CalendarEvent> events = R.calendarEvent().findAllEager().stream()
                .filter(ce -> ce.endDateTimeInZone(viewZoneId).isAfter(threshold))
                .filter(ce -> showHidden != null && showHidden || !ce.calendarSource().hidden())
                .filter(ce -> filterEventOnLocation(ce, locationId))
                .filter(ce -> filterEventOnDistance(ce, lat, lon, distance))
                .filter(ce -> filterEventOnLabels(ce, labelsInclude, labelsExclude))
                .toList();
        Map<LocalDate, List<CalendarEvent>> dateToEventsWithPossibleEmptyDates = events.stream()
                .filter(ce -> !ce.startDateTimeInZone(viewZoneId).toLocalDate().isAfter(renderEnd))
                .filter(ce -> !ce.endDateTimeInZone(viewZoneId).toLocalDate().isBefore(renderStart))
                .flatMap(ce -> ce.eventDates().stream().map(d -> Pair.of(d, ce))) // an event can span multiple dates, so introduce the event on every date
                .collect(Collectors.groupingBy(Pair::getLeft, Collectors.mapping(Pair::getRight, Collectors.toList())));
        Map<LocalDate, List<CalendarEvent>> dateToEvents = toBeRenderedDates.stream()
                .map(date -> Pair.of(date, dateToEventsWithPossibleEmptyDates.get(date) == null ? new ArrayList<CalendarEvent>() : dateToEventsWithPossibleEmptyDates.get(date)))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
        model.addAttribute("dateToEvents", dateToEvents);

        // The text of an event
        Map<CalendarEvent, String> eventToText = events.stream()
                .map(ce -> Pair.of(ce, ce.calendarSource().calendarLocation().name()))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
        model.addAttribute("eventToText", eventToText);

        // The description of an event
        Map<CalendarEvent, String> eventToTooltip = events.stream()
                .map(ce -> Pair.of(ce, (ce.determineSubject().isBlank() ? messageSource.getMessage("event.seeTheWebsite", null, locale) : ce.determineSubject())))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
        model.addAttribute("eventToTooltip", eventToTooltip);

        // labels
        Map<CalendarEvent, List<Label>> eventToLabels = events.stream()
                .map(ce -> Pair.of(ce, ce.labels()))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
        model.addAttribute("eventToLabels", eventToLabels);
        model.addAttribute("labelGroups", R.labelGroup().findAllByOrderByNameAsc());

        // done
        model.addAttribute("eventStartDateTimeComparator", Comparator.comparing((CalendarEvent e) -> e.startDateTimeInZone(viewZoneId)));
        return "month";
    }

    static boolean filterEventOnLocation(CalendarEvent ce, Long locationId) {
        return locationId == null || locationId.equals(ce.calendarSource().calendarLocation().id());
    }

    static boolean filterEventOnDistance(CalendarEvent ce, Double lat, Double lon, Integer d) {
        return lat == null || lon == null || d == null || d == 0
            || d > (int) calculateDistance(lat, lon, ce.calendarSource().calendarLocation().lat(), ce.calendarSource().calendarLocation().lon());
    }

    static boolean filterEventOnLabels(CalendarEvent ce, List<Label> labelsInclude, List<Label> labelsExclude) {
        List<Label> labels = ce.labels();
        for (Label label : labelsInclude) {
            if (!labels.contains(label)) {
                return false;
            }
        }
        for (Label label : labelsExclude) {
            if (labels.contains(label)) {
                return false;
            }
        }
        return true;
    }

    static List<Label> labelsNameToEntities(List<String> names) {
        return names.stream()
                .map(l -> R.label().findByName(l).orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    // The names of the days of the week, Monday first, capitalised the way a title starts.
    static List<String> weekdayNames(Locale locale) {
        return Arrays.stream(DayOfWeek.values())
                .map(day -> upperFirst(day.getDisplayName(TextStyle.FULL, locale)))
                .toList();
    }

    // the first code point, not the first char, so a name that starts with an accent is not cut in half
    private static String upperFirst(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        int firstCodePoint = value.codePointAt(0);
        int firstLength = Character.charCount(firstCodePoint);
        // Character.toUpperCase(int) is locale independent, unlike String.toUpperCase() which uses the default locale
        return new String(Character.toChars(Character.toUpperCase(firstCodePoint))) + value.substring(firstLength);
    }

    // https://www.baeldung.com/java-find-distance-between-points
    private static double calculateDistance(double startLat, double startLong, double endLat, double endLong) {

        double dLat = Math.toRadians(endLat - startLat);
        double dLong = Math.toRadians(endLong - startLong);

        startLat = Math.toRadians(startLat);
        endLat = Math.toRadians(endLat);

        double a = haversine(dLat) + Math.cos(startLat) * Math.cos(endLat) * haversine(dLong);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS * c;
    }

    private static double haversine(double val) {
        return Math.pow(Math.sin(val / 2), 2);
    }

    @Nullable
    private String baseUrl() {
        String baseUrl = environment.getProperty("baseUrl");
        if (LOGGER.isDebugEnabled()) LOGGER.debug("BaseUrl=" + baseUrl);
        return baseUrl;
    }
}
