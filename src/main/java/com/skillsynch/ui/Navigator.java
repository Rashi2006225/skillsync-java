package com.skillsynch.ui;
import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Switches between screens inside the one window. */
public final class Navigator {

    private static Stage stage;
    private static User currentUser;

    private Navigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    public static void showLogin() {
        currentUser = null;
        setRoot(LoginView.create());
    }

    public static void showSignup() {
        setRoot(SignupView.create());
    }

    public static void showDashboard(User user) {
        currentUser = user;
        Parent root = switch (user.getRole()) {
            case STUDENT -> StudentDashboardView.create(user);
            case COMPANY -> CompanyDashboardView.create(user);
            case ADMIN -> AdminDashboardView.create(user);
        };
        setRoot(root);
    }

    public static User currentUser() {
        return currentUser;
    }

    private static void setRoot(Parent root) {
        if (stage.getScene() == null) {
            stage.setScene(new Scene(root, 1000, 650));
        } else {
            stage.getScene().setRoot(root); // keeps the window size
        }
    }
}