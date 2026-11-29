package com.skillsynch.ui;

import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.Skill;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.service.ApplicationService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.skillsynch.util.FileOpener;
import java.nio.file.Path;

public class CompanyOpportunitiesTab implements Reloadable {

    private record ListData(List<Opportunity> opportunities, Map<String, String> skillNames) {
    }

    private final User user;
    private final VBox content = new VBox(14);
    private final ScrollPane root;
    private Map<String, String> skillNames = new HashMap<>();

    public CompanyOpportunitiesTab(User user) {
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
                    List<Opportunity> list = new ArrayList<>(Services.opportunity().listByCompany(user.getId()));
                    list.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt())); // newest first
                    Map<String, String> names = new HashMap<>();
                    for (Skill skill : Services.student().listSkills()) {
                        names.put(skill.name(), skill.displayName());
                    }
                    return new ListData(list, names);
                },
                this::showList,
                this::showError);
    }

    private void showError(Throwable ex) {
        content.getChildren().setAll(UiKit.subtext(Background.message(ex)));
    }

    // ---------- list of opportunities ----------

    private void showList(ListData data) {
        skillNames = data.skillNames();
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("My opportunities"));

        if (data.opportunities().isEmpty()) {
            content.getChildren().add(UiKit.subtext(
                    "You have not posted anything yet. Use the Post Opportunity tab."));
            return;
        }
        for (Opportunity o : data.opportunities()) {
            content.getChildren().add(buildOpportunityCard(o));
        }
    }

    private VBox buildOpportunityCard(Opportunity o) {
        boolean open = o.getStatus() == OpportunityStatus.OPEN;

        Label title = new Label(o.getTitle());
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label status = UiKit.badge(o.getStatus().name(), opportunityStatusColor(o.getStatus()));
        HBox titleRow = new HBox(12, title, status);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        String branches = o.getAllowedBranches().isEmpty() ? "All branches" : String.join(", ", o.getAllowedBranches());
        String deadline = o.getDeadline() == null ? "No deadline" : "Apply by " + o.getDeadline();
        Label details = UiKit.subtext(o.getType() + "  |  " + o.getPositions() + " position(s)  |  Min CGPA "
                + o.getMinCgpa() + "  |  " + branches + "  |  " + deadline);

        List<String> skillText = new ArrayList<>();
        for (RequiredSkill r : o.getRequiredSkills()) {
            skillText.add(skillNames.getOrDefault(r.name(), r.name())
                    + " (level " + r.minLevel() + (r.mandatory() ? ", must have" : "") + ")");
        }
        Label skills = UiKit.subtext("Skills: " + String.join(", ", skillText));

        Button view = new Button("View applicants");
        view.setOnAction(e -> openApplicants(o));

        Button close = new Button("Close opportunity");
        close.setDisable(!open);
        close.setOnAction(e -> {
            if (!confirm("Close '" + o.getTitle() + "'? Students will no longer see it.")) {
                return;
            }
            Background.run(
                    () -> {
                        Services.opportunity().close(user.getId(), o.getId());
                        return null;
                    },
                    done -> reload(),
                    ex -> UiKit.errorAlert(Background.message(ex)));
        });

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(titleRow, details, skills, new HBox(10, view, close));
        return box;
    }

    private static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    // ---------- applicants of one opportunity ----------

    private void openApplicants(Opportunity o) {
        content.getChildren().setAll(UiKit.subtext("Loading applicants..."));
        Background.run(
                () -> Services.application().listApplicants(user.getId(), o.getId()),
                applicants -> showApplicants(o, applicants),
                this::showError);
    }

    private void showApplicants(Opportunity o, List<ApplicationService.Applicant> applicants) {
        content.getChildren().clear();

        Button back = new Button("< Back to my opportunities");
        back.setOnAction(e -> reload());
        content.getChildren().addAll(
                back,
                UiKit.sectionTitle("Applicants for " + o.getTitle()),
                UiKit.subtext("Highest match score first."));

        if (applicants.isEmpty()) {
            content.getChildren().add(UiKit.subtext("No one has applied yet."));
            return;
        }
        for (ApplicationService.Applicant applicant : applicants) {
            content.getChildren().add(buildApplicantCard(o, applicant));
        }
    }

    private VBox buildApplicantCard(Opportunity o, ApplicationService.Applicant applicant) {
        Student student = applicant.student();
        Application app = applicant.application();

        Label name = new Label(student.getName());
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label status = UiKit.badge(app.getStatus().name().replace('_', ' '), statusColor(app.getStatus()));
        HBox nameRow = new HBox(12, name, status);
        nameRow.setAlignment(Pos.CENTER_LEFT);

        Label details = UiKit.subtext("Roll no " + student.getRollNo() + "  |  " + student.getBranch()
                + "  |  Year " + student.getYear() + "  |  CGPA " + student.getCgpa());

        ProgressBar bar = new ProgressBar(app.getMatchScore() / 100.0);
        bar.setPrefWidth(220);
        Label score = new Label(app.getMatchScore() + "% match");
        score.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #1f2a44;");
        HBox scoreRow = new HBox(12, bar, score);
        scoreRow.setAlignment(Pos.CENTER_LEFT);

        List<String> skillText = new ArrayList<>();
        for (SkillEntry entry : student.getSkills()) {
            skillText.add(skillNames.getOrDefault(entry.name(), entry.name()) + " (" + entry.level() + ")");
        }
        Label skills = UiKit.subtext(skillText.isEmpty()
                ? "No skills listed" : "Skills: " + String.join(", ", skillText));

        HBox actions = new HBox(10);
        switch (app.getStatus()) {
            case APPLIED -> {
                actions.getChildren().add(actionButton("Shortlist", ApplicationStatus.SHORTLISTED, o, app, false));
                actions.getChildren().add(actionButton("Reject", ApplicationStatus.REJECTED, o, app, true));
            }
            case SHORTLISTED -> {
                actions.getChildren().add(actionButton("Interview", ApplicationStatus.INTERVIEW, o, app, false));
                actions.getChildren().add(actionButton("Select", ApplicationStatus.SELECTED, o, app, false));
                actions.getChildren().add(actionButton("Reject", ApplicationStatus.REJECTED, o, app, true));
            }
            case INTERVIEW -> {
                actions.getChildren().add(actionButton("Select", ApplicationStatus.SELECTED, o, app, false));
                actions.getChildren().add(actionButton("Reject", ApplicationStatus.REJECTED, o, app, true));
            }
            default -> {
                // SELECTED, REJECTED and the OFFER statuses are handled elsewhere or are final
            }
        }

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(nameRow, details, scoreRow, skills, resumeRow(student, app));
        if (!actions.getChildren().isEmpty()) {
            box.getChildren().add(actions);
        }
        return box;
    }

    private Button actionButton(String text, ApplicationStatus newStatus, Opportunity o,
                                Application app, boolean danger) {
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
                    done -> openApplicants(o), // reload this applicant list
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
    private static String opportunityStatusColor(OpportunityStatus status) {
        return switch (status) {
            case OPEN -> "#2e7d32";
            case PENDING -> "#ef6c00";
            case REJECTED -> "#c62828";
            case CLOSED -> "#6b7280";
        };
    }
    /** A "View resume" button, only when the student has uploaded one. */
    private HBox resumeRow(Student student, Application app) {
        HBox row = new HBox(10);
        if (student.getResumeFileId() == null) {
            row.setManaged(false);
            row.setVisible(false);
            return row;
        }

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
        row.getChildren().add(view);
        return row;
    }
}