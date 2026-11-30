package com.skillsynch.ui;

import com.skillsynch.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
        AdminReportsTab reports = new AdminReportsTab(user);
        AdminApprovalsTab approvals = new AdminApprovalsTab(user);
        AdminPostingsTab postings = new AdminPostingsTab(user);
        AdminStudentsTab students = new AdminStudentsTab(user);
        AdminCompaniesTab companies = new AdminCompaniesTab(user);
        AdminOpportunitiesTab opportunities = new AdminOpportunitiesTab(user);
        AdminApplicationsTab applications = new AdminApplicationsTab(user);
        AdminOffersTab offers = new AdminOffersTab(user);
        AdminSkillsTab skills = new AdminSkillsTab(user);

        TabPane tabs = new TabPane(
                tab("Overview", overview, overview.root()),
                tab("Reports", reports, reports.root()),
                tab("Pending Approvals", approvals, approvals.root()),
                tab("Approve Postings", postings, postings.root()),
                tab("Students", students, students.root()),
                tab("Companies", companies, companies.root()),
                tab("Opportunities", opportunities, opportunities.root()),
                tab("Applications", applications, applications.root()),
                tab("Offers", offers, offers.root()),
                tab("Skills", skills, skills.root()));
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

        overview.reload();
        return root;
    }

    private static Tab tab(String title, Reloadable content, Node node) {
        Tab tab = new Tab(title, node);
        tab.setUserData(content);
        return tab;
    }
}