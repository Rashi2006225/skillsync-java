package com.skillsynch.ui;

import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.service.ApplicationService;
import com.skillsynch.util.FileOpener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.util.List;

/** Everyone who is shortlisted, in interview or selected, across all of the company's opportunities. */
public class CompanyShortlistedTab implements Reloadable {

    private final User user;
    private final VBox content = new VBox(14);
    private final ScrollPane root;

    public CompanyShortlistedTab(User user) {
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
                () -> Services.application().listShortlisted(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(List<ApplicationService.ShortlistedRow> rows) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Shortlisted students"));
        content.getChildren().add(UiKit.subtext(
                "Candidates who are shortlisted, in interview or selected, across all your opportunities. "
                        + "Highest match score first."));

        if (rows.isEmpty()) {
            content.getChildren().add(UiKit.subtext("Nobody has been shortlisted yet."));
            return;
        }
        for (ApplicationService.ShortlistedRow row : rows) {
            content.getChildren().add(buildCard(row));
        }
    }

    private VBox buildCard(ApplicationService.ShortlistedRow row) {
        Student student = row.student();
        Application app = row.application();
        Opportunity opportunity = row.opportunity();

        Label name = new Label(student.getName());
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label status = UiKit.badge(app.getStatus().name().replace('_', ' '), statusColor(app.getStatus()));
        HBox nameRow = new HBox(12, name, status);
        nameRow.setAlignment(Pos.CENTER_LEFT);

        ProgressBar bar = new ProgressBar(app.getMatchScore() / 100.0);
        bar.setPrefWidth(220);
        Label score = new Label(app.getMatchScore() + "% match");
        score.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #1f2a44;");
        HBox scoreRow = new HBox(12, bar, score);
        scoreRow.setAlignment(Pos.CENTER_LEFT);

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                nameRow,
                UiKit.subtext("Applied for: " + opportunity.getTitle()),
                UiKit.subtext("Roll no " + student.getRollNo() + "  |  " + student.getBranch()
                        + "  |  Year " + student.getYear() + "  |  CGPA " + student.getCgpa()),
                scoreRow);

        HBox actions = new HBox(10);
        if (student.getResumeFileId() != null) {
            actions.getChildren().add(resumeButton(student, app));
        }
        switch (app.getStatus()) {
            case SHORTLISTED -> {
                actions.getChildren().add(actionButton("Interview", ApplicationStatus.INTERVIEW, app, false));
                actions.getChildren().add(actionButton("Select", ApplicationStatus.SELECTED, app, false));
                actions.getChildren().add(actionButton("Reject", ApplicationStatus.REJECTED, app, true));
            }
            case INTERVIEW -> {
                actions.getChildren().add(actionButton("Select", ApplicationStatus.SELECTED, app, false));
                actions.getChildren().add(actionButton("Reject", ApplicationStatus.REJECTED, app, true));
            }
            case SELECTED -> box.getChildren().add(UiKit.subtext(
                    "Selected. Send the offer from the Offers tab."));
            default -> {
                // not shown in this list
            }
        }
        if (!actions.getChildren().isEmpty()) {
            box.getChildren().add(actions);
        }
        return box;
    }

    private Button resumeButton(Student student, Application app) {
        Button view = new Button("View resume");
        view.setOnAction(e -> {
            view.setDisable(true);
            Background.run(
                    () -> {
                        Path temp = FileOpener.tempFor(student.getResumeFileName());
                        Services.resume().downloadApplicantResume(user.getId(), app.getId(), temp);
                        FileOpener.open(temp);
                        return null;
                    },
                    done -> view.setDisable(false),
                    ex -> {
                        UiKit.errorAlert(Background.message(ex));
                        view.setDisable(false);
                    });
        });
        return view;
    }

    private Button actionButton(String text, ApplicationStatus newStatus, Application app, boolean danger) {
        Button button = new Button(text);
        if (danger) {
            button.setStyle("-fx-text-fill: #c62828;");
        }
        button.setOnAction(e -> {
            button.setDisable(true);
            Background.run(
                    () -> {
                        Services.application().updateStatus(user.getId(), app.getId(), newStatus);
                        return null;
                    },
                    done -> reload(),
                    ex -> {
                        UiKit.errorAlert(Background.message(ex));
                        button.setDisable(false);
                    });
        });
        return button;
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