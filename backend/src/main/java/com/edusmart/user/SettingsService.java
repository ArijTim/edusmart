package com.edusmart.user;

import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Admin-editable platform settings stored in {@code platform_settings}. */
@Service
@RequiredArgsConstructor
public class SettingsService {
    public static final String PLATFORM_NAME = "platform.name";
    public static final String REGISTRATION_ENABLED = "registration.enabled";
    public static final String DEFAULT_MAX_ATTEMPTS = "quiz.default-max-attempts";
    public static final String REMINDER_DAYS = "reminder.inactivity-days";

    /** Validation rule per known key; unknown keys cannot be written. */
    private static final Map<String, Predicate<String>> RULES = Map.of(
            PLATFORM_NAME, v -> !v.isBlank() && v.length() <= 60,
            REGISTRATION_ENABLED, v -> v.equals("true") || v.equals("false"),
            DEFAULT_MAX_ATTEMPTS, v -> v.matches("\\d{1,2}") && Integer.parseInt(v) >= 1 && Integer.parseInt(v) <= 20,
            REMINDER_DAYS, v -> v.matches("\\d{1,3}") && Integer.parseInt(v) >= 1 && Integer.parseInt(v) <= 365);

    private final PlatformSettingRepository repo;

    public record SettingDto(String key, String value, String description) {}

    @Transactional(readOnly = true)
    public List<SettingDto> all() {
        return repo.findAll(Sort.by("key")).stream()
                .map(s -> new SettingDto(s.getKey(), s.getValue(), s.getDescription())).toList();
    }

    @Transactional
    public SettingDto update(String key, String value) {
        PlatformSetting s = repo.findById(key).orElseThrow(() -> new NotFoundException("Unknown setting"));
        String v = value == null ? "" : value.trim();
        if (!RULES.getOrDefault(key, x -> false).test(v)) {
            throw new BadRequestException("Invalid value for " + key);
        }
        s.setValue(v);
        return new SettingDto(s.getKey(), s.getValue(), s.getDescription());
    }

    @Transactional(readOnly = true)
    public String get(String key, String fallback) {
        return repo.findById(key).map(PlatformSetting::getValue).orElse(fallback);
    }

    public boolean registrationEnabled() {
        return Boolean.parseBoolean(get(REGISTRATION_ENABLED, "true"));
    }

    public int defaultMaxAttempts() {
        return Integer.parseInt(get(DEFAULT_MAX_ATTEMPTS, "3"));
    }

    public int reminderDays() {
        return Integer.parseInt(get(REMINDER_DAYS, "7"));
    }
}
