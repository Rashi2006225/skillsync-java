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

public final class AdminDashboardView {

    private AdminDashboardView() {
    }

    public static Parent create(User user) {
        Label brand = new Label("SkillSynch");
        brand.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #3b5bdb;");
        Label who = UiKit.subtext(user.getEmail() + "  |  ADMIN");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> Navigator.showLogin());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(14, brand, spacer, who, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setStyle("-fx-background-color: white; -fx-border-color: #e5e7eb; -fx-border-width: 0 0 1 0;");

        AdminOverviewTab overview = new AdminOverviewTab(user);
        AdminApprovalsTab approvals = new AdminApprovalsTab(user);
        AdminPostingsTab postings = new AdminPostingsTab(user);

        Tab overviewTab = new Tab("Overview", overview.root());
        overviewTab.setUserData(overview);
        Tab approvalsTab = new Tab("Pending Approvals", approvals.root());
        approvalsTab.setUserData(approvals);
        Tab postingsTab = new Tab("Approve Postings", postings.root());
        postingsTab.setUserData(postings);

        TabPane tabs = new TabPane(overviewTab, approvalsTab, postingsTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, tab) -> {
            if (tab != null) {
                ((Reloadable) tab.getUserData()).reload();
            }
        });

        BorderPane root = new BorderPane();
        root.setTop(header);
        root.setCenter(tabs);
        root.setStyle("-fx-background-color: #f4f6fb;");

        overview.reload();
        return root;
    }
}