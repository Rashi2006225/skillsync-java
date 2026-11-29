package com.skillsynch.ui;

import com.skillsynch.model.User;
import com.skillsynch.service.DashboardService;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public class StudentHomeTab implements Reloadable {

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public StudentHomeTab(User user) {
        this.user = user;
        content.setPadding(new Insets(20));
        root = UiKit.scrollPage(content);
    }

    public Node root() {
        return root;
    }

    @Override
    public void reload() {
        Background.run(
                () -> Services.dashboard().studentSummary(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(DashboardService.StudentSummary s) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Dashboard"));

        if (!s.hasProfile()) {
            content.getChildren().add(UiKit.subtext(
                    "Welcome! Create your profile in the My Profile tab to see matches and to apply."));
        }

        FlowPane tiles = new FlowPane(14, 14);
        tiles.getChildren().addAll(
                UiKit.tile("Eligible opportunities", s.eligibleOpportunities()),
                UiKit.tile("Open opportunities", s.openOpportunities()),
                UiKit.tile("Applications", s.applications()),
                UiKit.tile("In progress", s.inProgress()),
                UiKit.tile("Pending offers", s.pendingOffers()),
                UiKit.tile("Accepted offers", s.acceptedOffers()));
        content.getChildren().add(tiles);

        VBox checklist = UiKit.plainCard();
        checklist.getChildren().addAll(
                UiKit.sectionTitle("Profile checklist"),
                checkLine(s.hasProfile(), "Profile created"),
                checkLine(s.skillCount() > 0, s.skillCount() == 0
                        ? "Add skills so that companies can match you"
                        : s.skillCount() + " skill(s) added"),
                checkLine(s.hasResume(), s.hasResume()
                        ? "Resume uploaded"
                        : "Upload your resume so that companies can read it"));
        content.getChildren().add(checklist);
    }

    private static Label checkLine(boolean done, String text) {
        Label label = new Label((done ? "\u2713  " : "\u2717  ") + text);
        label.setStyle("-fx-font-size: 14px; -fx-text-fill: " + (done ? "#2e7d32" : "#c62828") + ";");
        return label;
    }
}
