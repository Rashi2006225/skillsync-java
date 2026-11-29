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

public final class CompanyDashboardView {

    private CompanyDashboardView() {
    }

    public static Parent create(User user) {
        Label brand = new Label("SkillSynch");
        brand.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #3b5bdb;");
        Label who = UiKit.subtext(user.getEmail() + "  |  COMPANY");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> Navigator.showLogin());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(14, brand, spacer, who, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setStyle("-fx-background-color: white; -fx-border-color: #e5e7eb; -fx-border-width: 0 0 1 0;");

        CompanyHomeTab home = new CompanyHomeTab(user);
        CompanyOpportunitiesTab opportunities = new CompanyOpportunitiesTab(user);
        CompanyPostTab post = new CompanyPostTab(user);
        CompanyShortlistedTab shortlisted = new CompanyShortlistedTab(user);
        CompanyOffersTab offers = new CompanyOffersTab(user);
        CompanyProfileTab profile = new CompanyProfileTab(user);

        Tab homeTab = new Tab("Dashboard", home.root());
        homeTab.setUserData(home);
        Tab opportunitiesTab = new Tab("My Opportunities", opportunities.root());
        opportunitiesTab.setUserData(opportunities);
        Tab postTab = new Tab("Post Opportunity", post.root());
        postTab.setUserData(post);
        Tab shortlistedTab = new Tab("Shortlisted", shortlisted.root());
        shortlistedTab.setUserData(shortlisted);
        Tab offersTab = new Tab("Offers", offers.root());
        offersTab.setUserData(offers);
        Tab profileTab = new Tab("Company Profile", profile.root());
        profileTab.setUserData(profile);

        TabPane tabs = new TabPane(homeTab, opportunitiesTab, postTab, shortlistedTab, offersTab, profileTab);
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

        home.reload();
        return root;
    }
}