package com.edusmart.user;

import com.edusmart.common.PageResponse;
import com.edusmart.security.AuthUser;
import com.edusmart.user.UserDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    // ----- Own account (any authenticated user) -----

    @GetMapping("/users/me")
    public ProfileDto myProfile(@AuthenticationPrincipal AuthUser user) {
        return userService.profile(user.id());
    }

    @PutMapping("/users/me")
    public ProfileDto updateMyProfile(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(user.id(), req);
    }

    @PutMapping("/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ChangePasswordRequest req) {
        userService.changePassword(user.id(), req);
    }

    // ----- Administration (/api/admin/** is ADMIN-only in SecurityConfig) -----

    @GetMapping("/admin/users")
    public PageResponse<UserDto> search(@RequestParam(required = false) RoleName role,
                                        @RequestParam(required = false) String q,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return userService.search(role, q, page, size);
    }

    @PostMapping("/admin/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@Valid @RequestBody CreateUserRequest req) {
        return UserDto.from(userService.createUser(req.email(), req.password(), req.firstName(), req.lastName(), req.role()));
    }

    @PatchMapping("/admin/users/{id}/status")
    public UserDto setStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest req,
                             @AuthenticationPrincipal AuthUser admin) {
        return userService.setEnabled(id, req.enabled(), admin.id());
    }
}
