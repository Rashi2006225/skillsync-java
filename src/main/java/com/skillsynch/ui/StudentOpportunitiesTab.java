package com.skillsynch.ui;

import com.skillsynch.model.MatchResult;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.Skill;
import com.skillsynch.model.User;
import com.skillsynch.service.ApplicationService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentOpportunitiesTab implements Reloadable {

    private record Data(List<ApplicationService.OpportunityCard> cards, Map<String, String> skillNames) {
    }

    private final User user;
    private final VBox content = new VBox(14);
    private final ScrollPane root;

    public StudentOpportunitiesTab(User user) {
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
                    List<ApplicationService.OpportunityCard> cards =
                            Services.application().browseOpportunities(user.getId());
                    Map<String, String> names = new HashMap<>();
                    for (Skill skill : Services.student().listSkills()) {
                        names.put(skill.name(), skill.displayName());
                    }
                    return new Data(cards, names);
                },
                this::show,
                this::showError);
    }

    private void showError(Throwable ex) {
        String message = Background.message(ex);
        if (message.startsWith("Create your profile")) {
            message += " Open the My Profile tab to do that.";
        }
        content.getChildren().setAll(UiKit.subtext(message));
    }

    private void show(Data data) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Opportunities for you"));
        content.getChildren().add(UiKit.subtext(
                "Best matches first. \u2713 you meet it    ~ you have it but below the level    \u2717 you do not have it"));

        if (data.cards().isEmpty()) {
            content.getChildren().add(UiKit.subtext("No open opportunities right now. Check back soon."));
            return;
        }
        for (ApplicationService.OpportunityCard card : data.cards()) {
            content.getChildren().add(buildCard(card, data.skillNames()));
        }
    }

    private VBox buildCard(ApplicationService.OpportunityCard card, Map<String, String> names) {
        Opportunity o = card.opportunity();
        MatchResult r = card.result();

        VBox box = UiKit.plainCard();

        Label title = new Label(o.getTitle());
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label company = UiKit.subtext(card.companyName() + "  |  " + o.getType());

        String branches = o.getAllowedBranches().isEmpty() ? "All branches" : String.join(", ", o.getAllowedBranches());
        String deadline = o.getDeadline() == null ? "No deadline" : "Apply by " + o.getDeadline();
        Label details = UiKit.subtext("Min CGPA " + o.getMinCgpa() + "  |  " + branches + "  |  " + deadline);

        ProgressBar bar = new ProgressBar(r.score() / 100.0);
        bar.setPrefWidth(220);
        String scoreColor = r.score() >= 75 ? "#2e7d32" : (r.score() >= 40 ? "#ef6c00" : "#c62828");
        Label scoreLabel = new Label(r.score() + "% match");
        scoreLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: " + scoreColor + ";");
        HBox scoreRow = new HBox(12, bar, scoreLabel);
        scoreRow.setAlignment(Pos.CENTER_LEFT);

        box.getChildren().addAll(title, company, details);
        if (o.getDescription() != null && !o.getDescription().isBlank()) {
            box.getChildren().add(UiKit.subtext(o.getDescription()));
        }
        box.getChildren().add(scoreRow);

        for (RequiredSkill req : o.getRequiredSkills()) {
            String mark;
            String color;
            if (r.matched().contains(req.name())) {
                mark = "\u2713";
                color = "#2e7d32";
            } else if (r.partial().contains(req.name())) {
                mark = "~";
                color = "#ef6c00";
            } else {
                mark = "\u2717";
                color = "#c62828";
            }
            String label = names.getOrDefault(req.name(), req.name());
            String must = req.mandatory() ? "  (must have)" : "";
            Label skill = new Label(mark + "  " + label + "  - needs level " + req.minLevel() + must);
            skill.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 13px;");
            box.getChildren().add(skill);
        }

        if (!r.eligible()) {
            Label blockers = new Label("Not eligible: " + String.join("; ", r.blockers()));
            blockers.setWrapText(true);
            blockers.setStyle("-fx-text-fill: #c62828; -fx-font-size: 13px; -fx-font-weight: bold;");
            box.getChildren().add(blockers);
        }

        Button apply = UiKit.primaryButton(card.applied() ? "Applied" : "Apply");
        apply.setMaxWidth(160);
        apply.setDisable(card.applied() || !r.eligible());
        apply.setOnAction(e -> {
            apply.setDisable(true);
            Background.run(
                    () -> Services.application().apply(user.getId(), o.getId()),
                    applied -> {
                        UiKit.infoAlert("Applied! Your match score was " + applied.getMatchScore() + "%.");
                        reload();
                    },
                    ex -> {
                        UiKit.errorAlert(Background.message(ex));
                        apply.setDisable(false);
                    });
        });
        box.getChildren().add(apply);

        return box;
    }
}
