package com.edusmart.user;

import com.edusmart.user.SettingsService.SettingDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SettingsController {
    private final SettingsService settings;

    public record UpdateSettingRequest(@NotNull String value) {}

    /** Values the login/registration pages need before authentication. */
    @GetMapping("/settings/public")
    public Map<String, Object> publicSettings() {
        return Map.of("platformName", settings.get(SettingsService.PLATFORM_NAME, "EduSmart"),
                "registrationEnabled", settings.registrationEnabled());
    }

    @GetMapping("/admin/settings")
    public List<SettingDto> all() {
        return settings.all();
    }

    @PutMapping("/admin/settings/{key}")
    public SettingDto update(@PathVariable String key, @Valid @RequestBody UpdateSettingRequest req) {
        return settings.update(key, req.value());
    }
}
