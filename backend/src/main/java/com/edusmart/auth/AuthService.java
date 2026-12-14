package com.edusmart.auth;

import com.edusmart.auth.AuthDtos.*;
import com.edusmart.auth.RefreshTokenService.Issued;
import com.edusmart.common.Exceptions.ForbiddenException;
import com.edusmart.common.Exceptions.UnauthorizedException;
import com.edusmart.security.JwtService;
import com.edusmart.user.*;
import com.edusmart.user.UserDtos.UserDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {
    /** Same message for unknown e-mail and wrong password: prevents account enumeration. */
    static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository users;
    private final UserService userService;
    private final SettingsService settings;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokens;

    public record Session(AuthResponse response, Issued refreshToken) {}

    @Transactional
    public Session register(RegisterRequest req) {
        if (!settings.registrationEnabled()) {
            throw new ForbiddenException("Self-registration is currently disabled");
        }
        User user = userService.createUser(req.email(), req.password(), req.firstName(), req.lastName(), RoleName.STUDENT);
        return startSession(user);
    }

    @Transactional
    public Session login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(req.email().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        if (!user.isEnabled()) {
            throw new UnauthorizedException("This account is disabled");
        }
        user.setLastLoginAt(Instant.now());
        return startSession(user);
    }

    /**
     * Not transactional on purpose: {@link RefreshTokenService#rotate} must be able to commit the revocation of
     * every token (reuse detection) even though it then throws.
     */
    public Session refresh(String rawRefreshToken) {
        Issued issued = refreshTokens.rotate(rawRefreshToken);
        User user = issued.user();
        return new Session(new AuthResponse(jwtService.generateAccessToken(user), jwtService.accessTtlSeconds(),
                UserDto.from(user)), issued);
    }

    public void logout(String rawRefreshToken) {
        refreshTokens.revoke(rawRefreshToken);
    }

    private Session startSession(User user) {
        Issued refresh = refreshTokens.issue(user);
        return new Session(new AuthResponse(jwtService.generateAccessToken(user), jwtService.accessTtlSeconds(),
                UserDto.from(user)), refresh);
    }
}
