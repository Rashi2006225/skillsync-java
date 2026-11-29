package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Role;
import com.skillsynch.service.AuthService;

import java.util.Scanner;

/**
 * Run this once to create an admin account. Admins cannot sign up from the app.
 * Type the email and password in the Run window at the bottom of IntelliJ.
 */
public class CreateAdmin {

    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);

        System.out.print("Admin email: ");
        String email = in.nextLine().trim();
        System.out.print("Admin password (at least 8 characters): ");
        String password = in.nextLine();

        try {
            new AuthService().register(email, password, Role.ADMIN);
            System.out.println("Admin account created for " + email);
        } catch (IllegalArgumentException e) {
            System.out.println("Could not create admin: " + e.getMessage());
        } finally {
            MongoConfig.close();
        }
    }
}