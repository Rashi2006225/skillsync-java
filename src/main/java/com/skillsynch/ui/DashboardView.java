package com.skillsynch.ui;

import com.skillsynch.model.User;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** Placeholder. Real Student / Company / Admin dashboards come in the next steps. */
public final class DashboardView {

    private DashboardView() {
    }

    public static Parent create(User user) {
        Label title = UiKit.heading("Welcome!");
        Label info = UiKit.subtext(user.getEmail() + "  |  " + user.getRole());
        Label note = UiKit.subtext("Your " + user.getRole().name().toLowerCase()
                + " dashboard will appear here in the next step.");
        Button logout = UiKit.primaryButton("Log out");
        logout.setOnAction(e -> Navigator.showLogin());

        return UiKit.centeredCard(title, info, note, logout);
    }
}
