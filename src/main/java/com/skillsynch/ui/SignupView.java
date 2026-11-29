package com.skillsynch.ui;

import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import com.skillsynch.service.AuthService;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public final class SignupView {

    private SignupView() {
    }

    public static Parent create() {
        Label title = UiKit.heading("Create account");
        Label sub = UiKit.subtext("Students use their abc@thapar.edu email");

        ChoiceBox<String> role = new ChoiceBox<>(FXCollections.observableArrayList("Student", "Company"));
        role.setValue("Student");
        role.setMaxWidth(Double.MAX_VALUE);

        TextField email = UiKit.field("abc@thapar.edu");
        PasswordField password = UiKit.passwordField("Password (at least 8 characters)");
        PasswordField confirm = UiKit.passwordField("Confirm password");
        Label error = UiKit.errorLabel();
        Button create = UiKit.primaryButton("Create account");
        Hyperlink back = new Hyperlink("Already have an account? Sign in");
        back.setOnAction(e -> Navigator.showLogin());

        role.valueProperty().addListener((obs, oldValue, value) -> {
            boolean student = "Student".equals(value);
            email.setPromptText(student ? "abc@thapar.edu" : "hr@yourcompany.com");
            sub.setText(student ? "Students use their abc@thapar.edu email"
                    : "Companies can use any work email");
        });

        Runnable doCreate = () -> {
            UiKit.hideError(error);
            String emailText = email.getText();
            String passwordText = password.getText();
            Role selectedRole = "Student".equals(role.getValue()) ? Role.STUDENT : Role.COMPANY;

            if (!passwordText.equals(confirm.getText())) {
                UiKit.showError(error, "Passwords do not match");
                return;
            }

            create.setDisable(true);
            create.setText("Creating...");

            Task<User> task = new Task<>() {
                @Override
                protected User call() {
                    AuthService auth = Services.auth();
                    auth.register(emailText, passwordText, selectedRole);
                    return auth.login(emailText, passwordText).orElseThrow();
                }
            };

            task.setOnSucceeded(ev -> Navigator.showDashboard(task.getValue()));

            task.setOnFailed(ev -> {
                Throwable ex = task.getException();
                if (ex instanceof IllegalArgumentException) {
                    UiKit.showError(error, ex.getMessage()); // friendly validation message
                } else {
                    ex.printStackTrace();
                    UiKit.showError(error, "Could not reach the database. Check your internet and try again.");
                }
                create.setDisable(false);
                create.setText("Create account");
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        };

        create.setOnAction(e -> doCreate.run());
        confirm.setOnAction(e -> doCreate.run());

        return UiKit.centeredCard(title, sub, role, email, password, confirm, error, create, back);
    }
}
