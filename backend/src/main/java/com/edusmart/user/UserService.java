package com.edusmart.user;

import com.edusmart.common.Exceptions.*;
import com.edusmart.common.PageRequests;
import com.edusmart.common.PageResponse;
import com.edusmart.auth.RefreshTokenRepository;
import com.edusmart.user.UserDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final StudentProfileRepository studentProfiles;
    private final TeacherProfileRepository teacherProfiles;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokens;

    /** Creates a user and the profile matching its role. Used by registration and by administrators. */
    @Transactional
    public User createUser(String email, String rawPassword, String firstName, String lastName, RoleName roleName) {
        String normalizedEmail = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setRole(roles.findByName(roleName).orElseThrow());
        user = users.save(user);
        if (roleName == RoleName.STUDENT) {
            studentProfiles.save(new StudentProfile(user));
        } else if (roleName == RoleName.TEACHER) {
            teacherProfiles.save(new TeacherProfile(user));
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User require(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserDto> search(RoleName role, String q, int page, int size) {
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase() + "%";
        return PageResponse.of(users.search(role, pattern, PageRequests.of(page, size, Sort.by("createdAt").descending())),
                UserDto::from);
    }

    @Transactional
    public UserDto setEnabled(Long userId, boolean enabled, Long actingAdminId) {
        if (userId.equals(actingAdminId) && !enabled) {
            throw new BadRequestException("You cannot disable your own account");
        }
        User user = require(userId);
        user.setEnabled(enabled);
        if (!enabled) {
            // Ends every session now; the short-lived access token cannot be refreshed any more.
            refreshTokens.revokeAllForUser(userId, java.time.Instant.now());
        }
        return UserDto.from(user);
    }

    @Transactional(readOnly = true)
    public ProfileDto profile(Long userId) {
        User u = require(userId);
        StudentProfile sp = studentProfiles.findById(userId).orElse(null);
        TeacherProfile tp = teacherProfiles.findById(userId).orElse(null);
        return new ProfileDto(UserDto.from(u),
                sp != null ? sp.getBio() : tp != null ? tp.getBio() : null,
                sp != null ? sp.getEducationLevel() : null,
                sp != null ? sp.getLearningGoal() : null,
                tp != null ? tp.getExpertise() : null,
                tp != null ? tp.getWebsite() : null);
    }

    @Transactional
    public ProfileDto updateProfile(Long userId, UpdateProfileRequest req) {
        User u = require(userId);
        u.setFirstName(req.firstName().trim());
        u.setLastName(req.lastName().trim());
        studentProfiles.findById(userId).ifPresent(sp -> {
            sp.setBio(req.bio());
            sp.setEducationLevel(req.educationLevel());
            sp.setLearningGoal(req.learningGoal());
        });
        teacherProfiles.findById(userId).ifPresent(tp -> {
            tp.setBio(req.bio());
            tp.setExpertise(req.expertise());
            tp.setWebsite(req.website());
        });
        return profile(userId);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User u = require(userId);
        if (!passwordEncoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw new BadRequestException("The current password is incorrect");
        }
        u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        // A password change signs out every other device (including a possible attacker's).
        refreshTokens.revokeAllForUser(userId, java.time.Instant.now());
    }
}
