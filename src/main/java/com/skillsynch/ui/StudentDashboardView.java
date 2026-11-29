package com.skillsynch.ui;

import com.skillsynch.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public final class StudentDashboardView {

    private StudentDashboardView() {
    }

    public static Parent create(User user) {
        Label brand = new Label("SkillSynch");
        brand.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #3b5bdb;");
        Label who = UiKit.subtext(user.getEmail());
        Button logout = new Button("Log out");
        logout.setOnAction(e -> Navigator.showLogin());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(14, brand, spacer, who, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setStyle("-fx-background-color: white; -fx-border-color: #e5e7eb; -fx-border-width: 0 0 1 0;");

        StudentHomeTab home = new StudentHomeTab(user);
        StudentOpportunitiesTab opportunities = new StudentOpportunitiesTab(user);
        StudentProfileTab profile = new StudentProfileTab(user);
        StudentApplicationsTab applications = new StudentApplicationsTab(user);
        StudentOffersTab offers = new StudentOffersTab(user);

        Tab homeTab = new Tab("Dashboard", home.root());
        homeTab.setUserData(home);
        Tab opportunitiesTab = new Tab("Opportunities", opportunities.root());
        opportunitiesTab.setUserData(opportunities);
        Tab profileTab = new Tab("My Profile", profile.root());
        profileTab.setUserData(profile);
        Tab applicationsTab = new Tab("My Applications", applications.root());
        applicationsTab.setUserData(applications);
        Tab offersTab = new Tab("My Offers", offers.root());
        offersTab.setUserData(offers);

        TabPane tabs = new TabPane(homeTab, opportunitiesTab, profileTab, applicationsTab, offersTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // Every time a tab is opened, it reloads its data so it is never stale
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, tab) -> {
            if (tab != null) {
                ((Reloadable) tab.getUserData()).reload();
            }
        });

        BorderPane root = new BorderPane();
        root.setTop(header);
        root.setCenter(tabs);
        root.setStyle("-fx-background-color: #f4f6fb;");

        home.reload(); // first tab is open at start
        return root;
    }
}