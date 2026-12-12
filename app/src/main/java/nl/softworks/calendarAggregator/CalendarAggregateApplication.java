package nl.softworks.calendarAggregator;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import nl.softworks.calendarAggregator.infrastructure.http.PublicLocaleResolver;
import nl.softworks.calendarAggregator.infrastructure.jpa.RepoBaseImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

// TODO:
// - Extract generate events into application services
// - MCP om websites te kunnen lezen (is die beter dan onze eigen emulate webbrowser)
// - Thymeleaf heeft deprecation warnings tijdens het renderen
@SpringBootApplication
@EnableJpaRepositories(repositoryBaseClass = RepoBaseImpl.class)
@StyleSheet("context://aura/aura.css") // We cannot use Aura.STYLESHEET because the Vaadin application runs under a subfolder "/app".
public class CalendarAggregateApplication implements AppShellConfigurator {
	private static final Logger LOGGER = LoggerFactory.getLogger(CalendarAggregateApplication.class);
	private static final AtomicBoolean hsqldbStarted = new AtomicBoolean(false);

	public static void main(String[] args) {
		Locale.setDefault(Locale.ENGLISH); // English is the default of the public pages, see PublicLocaleResolver
		System.setProperty("liquibase.secureParsing", "false");
        System.setProperty("liquibase.duplicateFileMode", "WARN"); // springboot includes the db scripts twice
        System.setProperty("hsqldb.method_class_names", "org.jumpmind.symmetric.db.hsqldb.HsqlDbFunctions.*"); // for SymmetricDS
		SpringApplication.run(CalendarAggregateApplication.class, args);
	}

	@Bean
	public PublicLocaleResolver localeResolver(@Value("${baseUrl:http://localhost:8080}") String baseUrl) {
		return new PublicLocaleResolver(baseUrl); // Resolves the locale and stores it in a cookie stored on the user’s machine. https://lokalise.com/blog/spring-boot-internationalization/
	}

	@Bean
	public MessageSource messageSource() {
		return i18nMessageSource();
	}

	public static ReloadableResourceBundleMessageSource i18nMessageSource() {
		ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
		messageSource.setBasename("classpath:messages");
		messageSource.setDefaultEncoding("UTF-8");
		messageSource.setDefaultLocale(Locale.ENGLISH);
		// a language without its own value shows the English value, not the one of the machine the app runs on
		messageSource.setFallbackToSystemLocale(false);
		return messageSource;
	}
}
