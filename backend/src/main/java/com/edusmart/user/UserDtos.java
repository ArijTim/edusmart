package com.edusmart.user;

import jakarta.validation.constraints.*;

import java.time.Instant;

/** DTOs of the user module. */
public final class UserDtos {
    private UserDtos() {}

    public record UserDto(Long id, String email, String firstName, String lastName, String fullName,
                          RoleName role, boolean enabled, Instant createdAt, Instant lastLoginAt) {
        public static UserDto from(User u) {
            return new UserDto(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getFullName(),
                    u.roleName(), u.isEnabled(), u.getCreatedAt(), u.getLastLoginAt());
        }
    }

    public record ProfileDto(UserDto user, String bio, String educationLevel, String learningGoal,
                             String expertise, String website) {}

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName,
            @Size(max = 1000) String bio,
            @Size(max = 80) String educationLevel,
            @Size(max = 500) String learningGoal,
            @Size(max = 255) String expertise,
            @Size(max = 255) @Pattern(regexp = "^$|^https?://.+", message = "must be an http(s) URL") String website) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 100)
            @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE) String newPassword) {}

    public record CreateUserRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 100)
            @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE) String password,
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName,
            @NotNull RoleName role) {}

    public record UpdateStatusRequest(@NotNull Boolean enabled) {}
}
