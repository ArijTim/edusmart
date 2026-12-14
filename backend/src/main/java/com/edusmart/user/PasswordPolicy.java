package com.edusmart.user;

/** Password rule shared by registration, admin creation and password change. */
public final class PasswordPolicy {
    public static final String REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,100}$";
    public static final String MESSAGE = "must contain at least 8 characters, including a letter and a digit";

    private PasswordPolicy() {}
}
