package com.skillsynch.ui;

import com.skillsynch.model.User;
import com.skillsynch.service.DashboardService;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public class CompanyHomeTab implements Reloadable {

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public CompanyHomeTab(User user) {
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
                () -> Services.dashboard().companySummary(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(DashboardService.CompanySummary s) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Dashboard"));

        if (!s.hasProfile()) {
            content.getChildren().add(UiKit.subtext(
                    "Welcome! Create your company profile in the Company Profile tab. "
                            + "An admin must approve it before you can post."));
        } else if (!s.approved()) {
            content.getChildren().add(UiKit.badge("WAITING FOR ADMIN APPROVAL", "#ef6c00"));
        } else {
            content.getChildren().add(UiKit.badge("APPROVED", "#2e7d32"));
        }

        FlowPane tiles = new FlowPane(14, 14);
        tiles.getChildren().addAll(
                UiKit.tile("Postings", s.postings()),
                UiKit.tile("Waiting for approval", s.pendingPostings()),
                UiKit.tile("Open postings", s.openPostings()),
                UiKit.tile("Applications", s.applications()),
                UiKit.tile("Shortlisted / interview", s.inProgress()),
                UiKit.tile("Selected, offer to send", s.selected()),
                UiKit.tile("Pending offers", s.pendingOffers()),
                UiKit.tile("Accepted offers", s.acceptedOffers()));
        content.getChildren().add(tiles);
    }
}
