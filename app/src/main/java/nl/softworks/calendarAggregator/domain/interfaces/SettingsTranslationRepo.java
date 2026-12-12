package nl.softworks.calendarAggregator.domain.interfaces;

import nl.softworks.calendarAggregator.domain.entity.SettingsTranslation;

import java.util.List;
import java.util.Optional;

public interface SettingsTranslationRepo extends RepoBase<SettingsTranslation, Long> {
    Optional<SettingsTranslation> findByLocale(String locale);

    List<SettingsTranslation> findAllByOrderByLocaleAsc();
}
