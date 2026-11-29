package com.skillsynch.ui;

import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.User;
import com.skillsynch.service.ApplicationService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class StudentApplicationsTab implements Reloadable {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneId.systemDefault());

    private final User user;
    private final VBox content = new VBox(14);
    private final ScrollPane root;

    public StudentApplicationsTab(User user) {
        this.user = user;
        content.setPadding(new Insets(20));
        root = UiKit.scrollPage(content);
    }

    public Node root() {
        return root;
    }

    @Override
    public void reload() {
        content.getChildren().setAll(UiKit.subtext("Loading..."));
        Background.run(
                () -> Services.application().listMyApplicationDetails(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(List<ApplicationService.MyApplication> rows) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("My applications"));

        if (rows.isEmpty()) {
            content.getChildren().add(UiKit.subtext(
                    "You have not applied anywhere yet. Open the Opportunities tab to apply."));
            return;
        }

        for (ApplicationService.MyApplication row : rows) {
            Label title = new Label(row.title());
            title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
            Label company = UiKit.subtext(row.companyName());

            ApplicationStatus status = row.application().getStatus();
            Label statusBadge = UiKit.badge(status.name().replace('_', ' '), statusColor(status));
            Label score = new Label(row.application().getMatchScore() + "% match");
            score.setStyle("-fx-font-weight: bold; -fx-text-fill: #1f2a44;");
            Label date = UiKit.subtext("Applied on " + DATE.format(row.application().getAppliedAt()));

            HBox info = new HBox(14, statusBadge, score, date);
            info.setAlignment(Pos.CENTER_LEFT);

            VBox box = UiKit.plainCard();
            box.getChildren().addAll(title, company, info);
            content.getChildren().add(box);
        }
    }

    private static String statusColor(ApplicationStatus status) {
        return switch (status) {
            case APPLIED -> "#6b7280";
            case SHORTLISTED, INTERVIEW -> "#ef6c00";
            case SELECTED, OFFER_ACCEPTED -> "#2e7d32";
            case REJECTED, OFFER_REJECTED -> "#c62828";
            case OFFER_EXTENDED -> "#3b5bdb";
        };
    }
}