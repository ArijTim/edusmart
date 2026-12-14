package com.edusmart.security;

import com.edusmart.user.RoleName;

/** The authenticated principal, rebuilt from the JWT claims on every request (no database hit). */
public record AuthUser(Long id, String email, RoleName role) {
    public boolean isAdmin() { return role == RoleName.ADMIN; }
    public boolean isTeacher() { return role == RoleName.TEACHER; }
    public boolean isStudent() { return role == RoleName.STUDENT; }
}
