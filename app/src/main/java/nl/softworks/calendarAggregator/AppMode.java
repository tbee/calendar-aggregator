package nl.softworks.calendarAggregator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

// The application runs in a writer mode (owns the schema, scrapes, schedules) or in a reader mode
// (public pages only, never writes). This is the single place that interprets the flag, so every
// component that would write asks this bean instead of parsing calendaraggregator.app.mode itself.
// The value is deployment specific, e.g. "writer", "reader" or "dancemoments-reader-svc".
@Component
public class AppMode {
    public static final String PROPERTY_NAME = "calendaraggregator.app.mode";

    private final String mode;

    public AppMode(@Value("${calendaraggregator.app.mode:}") String mode) {
        this.mode = mode == null ? "" : mode.trim();
    }

    // static, because ApplicationPrepared runs before the beans exist
    public static boolean isReader(String mode) {
        return mode != null && mode.toLowerCase(Locale.ROOT).contains("reader");
    }

    // the configured value, for logging
    public String mode() {
        return mode;
    }

    // a reader never writes; anything else is a writer
    public boolean isReader() {
        return isReader(mode);
    }

    public boolean isWriter() {
        return !isReader();
    }
}
