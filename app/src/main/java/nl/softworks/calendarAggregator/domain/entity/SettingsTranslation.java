package nl.softworks.calendarAggregator.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotNull;
import nl.softworks.calendarAggregator.domain.service.SupportedLocales;

/**
 * The texts of the public pages in one language.
 * <p>
 * Every field is optional: a blank value means the English value of {@link Settings} is used. Only the locale is
 * required, and only a locale the site speaks can be stored.
 */
@Entity
public class SettingsTranslation extends EntityBase<SettingsTranslation> {

	@NotNull
	@Column(length = 8)
	protected String locale;
	static public final String LOCALE = "locale";
	public String locale() {
		return locale;
	}
	public SettingsTranslation locale(String v) {
		// an unsupported language is stored as empty, so @NotNull reports it
		this.locale = SupportedLocales.parse(v).map(SupportedLocales::tag).orElse(null);
		return this;
	}

	@Column(length = 255)
	protected String title;
	static public final String TITLE = "title";
	public String title() {
		return title;
	}
	public SettingsTranslation title(String v) {
		this.title = v;
		return this;
	}

	@Column(length = 255)
	protected String subtitle;
	static public final String SUBTITLE = "subtitle";
	public String subtitle() {
		return subtitle;
	}
	public SettingsTranslation subtitle(String v) {
		this.subtitle = v;
		return this;
	}

	@Column(length = 1000)
	protected String disclaimer;
	static public final String DISCLAIMER = "disclaimer";
	public String disclaimer() {
		return disclaimer;
	}
	public SettingsTranslation disclaimer(String v) {
		this.disclaimer = v;
		return this;
	}

	public String toString() {
		return super.toString() //
		     + ",locale=" + locale
		     ;
	}
}
