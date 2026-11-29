package com.skillsynch.ui;

import com.skillsynch.model.User;
import javafx.concurrent.Task;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.Optional;

public final class LoginView {

    private LoginView() {
    }

    public static Parent create() {
        Label title = UiKit.heading("SkillSynch");
        Label sub = UiKit.subtext("Sign in to find the right opportunity");
        TextField email = UiKit.field("abc@thapar.edu");
        PasswordField password = UiKit.passwordField("Password");
        Label error = UiKit.errorLabel();
        Button login = UiKit.primaryButton("Sign in");
        Hyperlink signup = new Hyperlink("New here? Create an account");
        signup.setOnAction(e -> Navigator.showSignup());

        Runnable doLogin = () -> {
            UiKit.hideError(error);
            String emailText = email.getText();
            String passwordText = password.getText();

            if (emailText.isBlank() || passwordText.isEmpty()) {
                UiKit.showError(error, "Enter your email and password");
                return;
            }

            login.setDisable(true);
            login.setText("Signing in...");

            // Database + BCrypt take time, so run off the UI thread
            Task<Optional<User>> task = new Task<>() {
                @Override
                protected Optional<User> call() {
                    return Services.auth().login(emailText, passwordText);
                }
            };

            task.setOnSucceeded(ev -> {
                Optional<User> user = task.getValue();
                if (user.isPresent()) {
                    Navigator.showDashboard(user.get());
                } else {
                    UiKit.showError(error, "Wrong email or password");
                    login.setDisable(false);
                    login.setText("Sign in");
                }
            });

            task.setOnFailed(ev -> {
                task.getException().printStackTrace();
                UiKit.showError(error, "Could not reach the database. Check your internet and try again.");
                login.setDisable(false);
                login.setText("Sign in");
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        };

        login.setOnAction(e -> doLogin.run());
        password.setOnAction(e -> doLogin.run()); // Enter key in the password box

        return UiKit.centeredCard(title, sub, email, password, error, login, signup);
    }
}