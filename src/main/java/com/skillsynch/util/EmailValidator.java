package com.skillsynch.util;

import java.util.regex.Pattern;

/** Email checks for login. Students must use abc@thapar.edu, others can use any email. */
public final class EmailValidator {

    private static final Pattern THAPAR_EMAIL =
            Pattern.compile("^[a-z0-9._%+-]+@thapar\\.edu$");

    private static final Pattern ANY_EMAIL =
            Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");

    private EmailValidator() {
    }

    /** Trims and lower-cases so "ABC@Thapar.edu " and "abc@thapar.edu" are the same user. */
    public static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    /** For student accounts: must be abc@thapar.edu */
    public static boolean isValid(String email) {
        return THAPAR_EMAIL.matcher(normalize(email)).matches();
    }

    /** For company and admin accounts: any normal email address. */
    public static boolean isValidAny(String email) {
        return ANY_EMAIL.matcher(normalize(email)).matches();
    }
}