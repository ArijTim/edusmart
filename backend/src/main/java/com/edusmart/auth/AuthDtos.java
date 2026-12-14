package com.edusmart.auth;

import com.edusmart.user.PasswordPolicy;
import com.edusmart.user.UserDtos.UserDto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 100)
            @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE) String password,
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    /** The refresh token is NOT in the body: it travels in an HttpOnly cookie. */
    public record AuthResponse(String accessToken, long expiresIn, UserDto user) {}
}
