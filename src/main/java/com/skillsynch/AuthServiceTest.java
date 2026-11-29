package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Role;
import com.skillsynch.service.AuthService;

/** Run once: registers a test student, then tries a right and a wrong login. */
public class AuthServiceTest {

    public static void main(String[] args) {
        AuthService auth = new AuthService();
        String email = "test.student@thapar.edu";

        try {
            auth.register(email, "Test@12345", Role.STUDENT);
            System.out.println("1. Registered " + email);
        } catch (IllegalArgumentException e) {
            System.out.println("1. Register skipped: " + e.getMessage());
        }

        try {
            auth.register("someone@gmail.com", "Test@12345", Role.STUDENT);
        } catch (IllegalArgumentException e) {
            System.out.println("2. Bad email rejected: " + e.getMessage());
        }

        System.out.println("3. Login with correct password: "
                + auth.login(email, "Test@12345").isPresent());
        System.out.println("4. Login with wrong password:   "
                + auth.login(email, "wrongpass").isPresent());

        MongoConfig.close();
    }
}
