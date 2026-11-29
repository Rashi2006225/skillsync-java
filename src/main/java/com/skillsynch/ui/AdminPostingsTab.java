package com.skillsynch.ui;

import com.skillsynch.model.Opportunity;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.Skill;
import com.skillsynch.model.User;
import com.skillsynch.service.AdminService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminPostingsTab implements Reloadable {

    private record Data(List<AdminService.PendingOpportunity> rows, Map<String, String> skillNames) {
    }

    private final User user;
    private final VBox content = new VBox(14);
    private final ScrollPane root;

    public AdminPostingsTab(User user) {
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
                () -> {
                    List<AdminService.PendingOpportunity> rows = Services.admin().listPendingOpportunities(user.getId());
                    Map<String, String> names = new HashMap<>();
                    for (Skill skill : Services.student().listSkills()) {
                        names.put(skill.name(), skill.displayName());
                    }
                    return new Data(rows, names);
                },
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(Data data) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Postings waiting for approval"));
        content.getChildren().add(UiKit.subtext("Students see a posting only after you approve it."));

        if (data.rows().isEmpty()) {
            content.getChildren().add(UiKit.subtext("No postings are waiting for approval."));
            return;
        }
        for (AdminService.PendingOpportunity row : data.rows()) {
            content.getChildren().add(buildCard(row, data.skillNames()));
        }
    }

    private VBox buildCard(AdminService.PendingOpportunity row, Map<String, String> names) {
        Opportunity o = row.opportunity();

        Label title = new Label(o.getTitle());
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");

        String branches = o.getAllowedBranches().isEmpty() ? "All branches" : String.join(", ", o.getAllowedBranches());
        String deadline = o.getDeadline() == null ? "No deadline" : "Apply by " + o.getDeadline();

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                title,
                UiKit.subtext("Company: " + row.companyName()),
                UiKit.subtext(o.getType() + "  |  " + o.getPositions() + " position(s)  |  Min CGPA "
                        + o.getMinCgpa() + "  |  " + branches + "  |  " + deadline));

        if (o.getDescription() != null && !o.getDescription().isBlank()) {
            box.getChildren().add(UiKit.subtext(o.getDescription()));
        }
        for (RequiredSkill r : o.getRequiredSkills()) {
            box.getChildren().add(UiKit.subtext("Needs " + names.getOrDefault(r.name(), r.name())
                    + " at level " + r.minLevel() + ", importance " + r.weight()
                    + (r.mandatory() ? ", must have" : "")));
        }

        Button approve = UiKit.primaryButton("Approve");
        approve.setMaxWidth(160);
        Button reject = new Button("Reject");
        reject.setStyle("-fx-text-fill: #c62828;");

        approve.setOnAction(e -> decide(o, true, approve, reject));
        reject.setOnAction(e -> {
            if (confirm("Reject '" + o.getTitle() + "' from " + row.companyName() + "? Students will never see it.")) {
                decide(o, false, approve, reject);
            }
        });

        HBox actions = new HBox(10, approve, reject);
        actions.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().add(actions);
        return box;
    }

    private void decide(Opportunity o, boolean approve, Button approveButton, Button rejectButton) {
        approveButton.setDisable(true);
        rejectButton.setDisable(true);

        Background.run(
                () -> {
                    if (approve) {
                        Services.admin().approveOpportunity(user.getId(), o.getId());
                    } else {
                        Services.admin().rejectOpportunity(user.getId(), o.getId());
                    }
                    return null;
                },
                done -> {
                    UiKit.infoAlert((approve ? "Approved: " : "Rejected: ") + o.getTitle());
                    reload();
                },
                ex -> {
                    UiKit.errorAlert(Background.message(ex));
                    reload();
                });
    }

    private static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}