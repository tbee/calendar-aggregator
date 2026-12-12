package nl.softworks.calendarAggregator.infrastructure.vdn.form;

import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.ValidationException;
import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;
import nl.softworks.calendarAggregator.domain.service.SupportedLocales;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.tbee.webstack.vdn.form.AbstractCrudFormLayout;

public class SettingsTranslationForm extends AbstractCrudFormLayout<SettingsTranslation> {
	private static final Logger LOGGER = LoggerFactory.getLogger(SettingsTranslationForm.class);

	private final Binder<SettingsTranslation> binder = new Binder<>();

	// only the languages the site speaks can be chosen, English is the default and lives in Settings
	private final Select<String> localeSelect = new Select<>("Locale");
	private final TextField titleTextField = new TextField("Title");
	private final TextField subtitleTextField = new TextField("Subtitle");
	private final TextArea disclaimerTextField = new TextArea("Disclaimer");

	public SettingsTranslationForm() {
		localeSelect.setItems(SupportedLocales.TAGS.stream().filter(t -> !"en".equals(t)).toList());
		disclaimerTextField.setWidthFull();

		add(localeSelect, titleTextField, subtitleTextField, disclaimerTextField);
		setColspan(disclaimerTextField, 2);

		// the entity normalises the locale, so the selected tag can be bound directly
		binder.forField(localeSelect).bind(SettingsTranslation::locale, SettingsTranslation::locale);
		binder.forField(titleTextField).bind(SettingsTranslation::title, SettingsTranslation::title);
		binder.forField(subtitleTextField).bind(SettingsTranslation::subtitle, SettingsTranslation::subtitle);
		binder.forField(disclaimerTextField).bind(SettingsTranslation::disclaimer, SettingsTranslation::disclaimer);
	}

	@Override
	public SettingsTranslationForm populateWith(SettingsTranslation v) {
		binder.readBean(v);
		return this;
	}

	@Override
	public SettingsTranslationForm writeTo(SettingsTranslation v) throws ValidationException {
		binder.writeBean(v);
		return this;
	}
}
