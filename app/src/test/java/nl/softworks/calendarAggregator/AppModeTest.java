package nl.softworks.calendarAggregator;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The one place that reads {@code calendaraggregator.app.mode}, and the two startup write paths it must switch off
 * for a reader: the Liquibase migrations (disabled before the beans exist) and the admin/scheduler
 * (see {@link ApplicationEvents}).
 */
class AppModeTest {

    @Test
    void aModeThatMentionsReaderIsAReader() {
        assertTrue(AppMode.isReader("reader"));
        assertTrue(AppMode.isReader("ReadOnly-Reader"));
        assertTrue(AppMode.isReader("dancemoments-reader-svc"));
    }

    @Test
    void anAbsentOrWriterModeIsAWriter() {
        assertFalse(AppMode.isReader(null));
        assertFalse(AppMode.isReader(""));
        assertFalse(AppMode.isReader("writer"));
        assertTrue(new AppMode("writer").isWriter());
    }

    @Test
    void aReaderDoesNotMigrate() {
        assertEquals("false", prepare("reader").getProperty("spring.liquibase.enabled"));
    }

    @Test
    void aWriterMigrates() {
        assertNull(prepare("writer").getProperty("spring.liquibase.enabled"));
    }

    // run the startup listener the way Spring Boot does, on an environment that starts no HSQLDB
    private ConfigurableEnvironment prepare(String appMode) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                AppMode.PROPERTY_NAME, appMode,
                "calendaraggregator.hsqldb.start", "false")));

        GenericApplicationContext context = new GenericApplicationContext();
        context.setEnvironment(environment);
        new ApplicationPrepared().onApplicationEvent(
                new ApplicationPreparedEvent(new SpringApplication(), new String[0], context));
        return context.getEnvironment();
    }
}
