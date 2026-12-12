package nl.softworks.calendarAggregator.domain.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The three message bundles belong together: every key the pages use exists in all of them, the translations do
 * not drift apart, and the date notation keeps a date on one line.
 */
class MessageBundleTest {

    private static final List<String> TEMPLATES = List.of(
            "templates/template.html",
            "templates/month.html",
            "templates/list.html");

    // keys the controller, PageMeta and SiteText read without a template mentioning them
    private static final List<String> JAVA_KEYS = List.of(
            "pageMeta.title.calendar",
            "pageMeta.title.list",
            "settings.fallback.title",
            "settings.fallback.subtitle",
            "event.seeTheWebsite",
            "format.dateTime",
            "format.monthDay",
            "format.time");

    private static Properties load(String name) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = MessageBundleTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(in, name);
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    private static String read(String name) throws IOException {
        try (InputStream in = MessageBundleTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // every #{...} in the templates, cut at the argument list
    private static Set<String> keysOfThePages() throws IOException {
        Pattern pattern = Pattern.compile("#\\{([A-Za-z0-9_.]+)");
        Set<String> keys = new HashSet<>(JAVA_KEYS);
        for (String template : TEMPLATES) {
            Matcher matcher = pattern.matcher(read(template));
            while (matcher.find()) {
                keys.add(matcher.group(1));
            }
        }
        return keys;
    }

    @Test
    void everyKeyThePagesUseExistsInEveryBundle() throws IOException {
        Properties base = load("messages.properties");
        Properties nl = load("messages_nl.properties");
        Properties de = load("messages_de.properties");
        Set<String> keys = keysOfThePages();
        assertTrue(keys.size() > 20, "found only " + keys.size() + " keys");

        for (String key : keys) {
            assertTrue(base.containsKey(key), "messages.properties misses " + key);
            assertTrue(nl.containsKey(key), "messages_nl.properties misses " + key);
            assertTrue(de.containsKey(key), "messages_de.properties misses " + key);
        }
    }

    @Test
    void theTranslationsDoNotDriftApartAndAddNothing() throws IOException {
        Properties base = load("messages.properties");
        Properties nl = load("messages_nl.properties");
        Properties de = load("messages_de.properties");

        // base is a superset of the translations (the Passay texts are not translated), and the two translations
        // cover the same keys
        assertTrue(base.keySet().containsAll(nl.keySet()), "nl has a key the base does not have");
        assertTrue(base.keySet().containsAll(de.keySet()), "de has a key the base does not have");
        assertTrue(nl.keySet().equals(de.keySet()), "nl and de do not have the same keys");
    }

    @Test
    void theWeekdayNamesComeFromTheLocaleNotTheBundle() throws IOException {
        for (Properties bundle : List.of(load("messages.properties"), load("messages_nl.properties"), load("messages_de.properties"))) {
            assertTrue(bundle.stringPropertyNames().stream().noneMatch(key -> key.startsWith("weekday.")),
                    "weekday names are computed from the locale");
        }
    }

    @Test
    void theDateTimeNotationDoesNotBreakInsideADate() throws IOException {
        LocalDateTime moment = LocalDateTime.of(2026, 12, 14, 19, 30);
        Map<Locale, Properties> bundles = Map.of(
                Locale.ENGLISH, load("messages.properties"),
                Locale.of("nl"), load("messages_nl.properties"),
                Locale.of("de"), load("messages_de.properties"));

        bundles.forEach((locale, bundle) -> {
            String pattern = bundle.getProperty("format.dateTime");
            assertNotNull(pattern, locale + " has no format.dateTime");
            String rendered = DateTimeFormatter.ofPattern(pattern, locale).format(moment);

            // a normal hyphen inside a date is a place the first column of the list may wrap
            assertFalse(rendered.matches(".*\\d\\u002D\\d.*"), locale + " breaks a date: " + rendered);
            assertTrue(rendered.startsWith(DateTimeFormatter.ofPattern("E", locale).format(moment)),
                    locale + " does not start with the day: " + rendered);
            if (!Locale.of("de").equals(locale)) {
                // English and Dutch use the non-breaking hyphen
                assertTrue(rendered.contains("\u2011"), locale + " has no non-breaking hyphen: " + rendered);
            }
        });
    }
}
