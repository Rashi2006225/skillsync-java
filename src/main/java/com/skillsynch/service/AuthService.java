package com.skillsynch.service;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import com.skillsynch.repository.UserRepository;
import com.skillsynch.util.EmailValidator;
import com.skillsynch.util.PasswordUtil;

import java.util.Optional;

public class AuthService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository = new UserRepository();

    /** Creates a new account. Throws IllegalArgumentException with a user-friendly message. */
    public User register(String email, String password, Role role) {
        String normalized = EmailValidator.normalize(email);

        boolean emailOk = role == Role.STUDENT
                ? EmailValidator.isValid(normalized)
                : EmailValidator.isValidAny(normalized);
        if (!emailOk) {
            throw new IllegalArgumentException(role == Role.STUDENT
                    ? "Email must be in the format abc@thapar.edu"
                    : "Please enter a valid email address");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }

        User user = new User();
        user.setEmail(normalized);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setRole(role);

        try {
            return userRepository.insert(user);
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY) {
                throw new IllegalArgumentException("This email is already registered");
            }
            throw e;
        }
    }

    /** Returns the user if email + password are correct, otherwise empty. */
    public Optional<User> login(String email, String password) {
        if (password == null) {
            return Optional.empty();
        }
        return userRepository.findByEmail(EmailValidator.normalize(email))
                .filter(User::isActive)
                .filter(u -> PasswordUtil.matches(password, u.getPasswordHash()));
    }
}
