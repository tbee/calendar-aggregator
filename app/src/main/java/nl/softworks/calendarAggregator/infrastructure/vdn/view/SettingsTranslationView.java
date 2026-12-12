package nl.softworks.calendarAggregator.infrastructure.vdn.view;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import nl.softworks.calendarAggregator.domain.ValidationException;
import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;
import nl.softworks.calendarAggregator.domain.interfaces.R;
import nl.softworks.calendarAggregator.infrastructure.vdn.CalendarAggregatorAppLayout;
import nl.softworks.calendarAggregator.infrastructure.vdn.form.SettingsTranslationForm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.tbee.webstack.vdn.component.CrudComponent;

import java.util.Optional;

@Route("/settingstranslation")
@StyleSheet("vaadin.css")
@RolesAllowed("ROLE_ADMIN")
public class SettingsTranslationView extends CalendarAggregatorAppLayout implements AfterNavigationObserver {
	private static final Logger LOGGER = LoggerFactory.getLogger(SettingsTranslationView.class);

	private final CrudComponent<SettingsTranslation> crudComponent;

	public SettingsTranslationView() {
		super("Translation");
		tabs.setSelectedTab(settingsTranslationTab);
		setContent(crudComponent = new CrudComponent<>(getPageTitle()
				, SettingsTranslation::new
				, p -> save(p)
				, p -> R.settingsTranslation().delete(p)
				, () -> R.settingsTranslation().findAllByOrderByLocaleAsc()
				, SettingsTranslationForm::new
				, grid -> {
					grid.addColumn(SettingsTranslation::locale).setHeader("Locale");
					grid.addColumn(SettingsTranslation::title).setHeader("Title");
				}));
	}

	@Override
	public void afterNavigation(AfterNavigationEvent event) {
		crudComponent.reloadGrid();
	}

	private void save(SettingsTranslation settingsTranslation) {
		// the locale is the key of this table, so it must be present and unique
		String locale = settingsTranslation.locale();
		if (locale == null || locale.isBlank()) {
			throw new ValidationException("Locale is required");
		}
		Optional<SettingsTranslation> existing = R.settingsTranslation().findByLocale(locale);
		if (existing.isPresent() && existing.get().id() != settingsTranslation.id()) {
			throw new ValidationException("Translation for locale '" + locale + "' already exists");
		}
		R.settingsTranslation().save(settingsTranslation);
	}
}
