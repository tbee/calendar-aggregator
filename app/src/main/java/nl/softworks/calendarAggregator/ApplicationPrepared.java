package nl.softworks.calendarAggregator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.tbee.webstack.hsqldb.HsqlEmbeddedServer;

import java.util.Map;

/**
 * Must be registered in META-INF/spring.factories like so:
 * org.springframework.context.ApplicationListener=nl.softworks.calendarAggregator.ApplicationPrepared
 */
public class ApplicationPrepared implements ApplicationListener<ApplicationPreparedEvent> {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationPrepared.class);

    @Override
    public void onApplicationEvent(ApplicationPreparedEvent event) {
        ConfigurableEnvironment environment = event.getApplicationContext().getEnvironment();

        // A reader never migrates: the writer owns the schema. This listener runs before the beans are created,
        // so Liquibase's @ConditionalOnProperty(spring.liquibase.enabled) still sees this override.
        String appMode = environment.getProperty(AppMode.PROPERTY_NAME, "");
        if (AppMode.isReader(appMode)) {
            if (LOGGER.isInfoEnabled()) LOGGER.info("Liquibase is disabled because {} is '{}'", AppMode.PROPERTY_NAME, appMode);
            environment.getPropertySources().addFirst(new MapPropertySource("reader-mode",
                    Map.of("spring.liquibase.enabled", "false")));
        }

        String url = environment.getProperty("spring.datasource.url");
        String username = environment.getProperty("spring.datasource.username");
        String password = environment.getProperty("spring.datasource.password");

        boolean hsqlStart = Boolean.parseBoolean(environment.getProperty("calendaraggregator.hsqldb.start", "true"));
        if (!hsqlStart) {
            if (LOGGER.isInfoEnabled()) LOGGER.info("HSQLDB is not started, as configured in calendaraggregator.hsqldb.start");
            return;
        }

        // Only start HSQLDB if the URL is for HSQLDB
        if (url == null || !url.startsWith("jdbc:hsqldb:")) {
            if (LOGGER.isInfoEnabled()) LOGGER.info("HSQLDB is not started, because the datasource URL is not HSQLDB");
            return;
        }

        // Start HSQLDB
        new HsqlEmbeddedServer()
                .portFromUrl(url)
                .username(username)
                .password(password)
                .databaseFromUrl(url)
                .start();
    }
}
