package com.skillsynch.ui;

import com.skillsynch.model.User;
import com.skillsynch.service.ResumeService;
import com.skillsynch.service.SkillExtractor;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** "Import skills from your resume" card on the student's profile tab. */
public final class ResumeImportCard {

    private static final String CHOOSE_TEXT = "Choose resume file...";

    private record Row(SkillExtractor.SuggestedSkill skill, CheckBox use, ChoiceBox<Integer> level) {
    }

    private ResumeImportCard() {
    }

    public static VBox create(User user, Runnable onDone) {
        VBox card = UiKit.plainCard();
        Button choose = UiKit.primaryButton(CHOOSE_TEXT);
        choose.setMaxWidth(220);
        Label error = UiKit.errorLabel();
        VBox results = new VBox(8);

        card.getChildren().addAll(
                UiKit.sectionTitle("Import skills from your resume"),
                UiKit.subtext("Supported: PDF, DOCX or TXT (up to 5 MB). Your file stays on your computer; "
                        + "only the skills you confirm are saved."),
                choose, error, results);

        choose.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose your resume");
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Resume files", "*.pdf", "*.docx", "*.txt"));
            File file = chooser.showOpenDialog(choose.getScene().getWindow());
            if (file == null) {
                return; // cancelled
            }

            UiKit.hideError(error);
            results.getChildren().clear();
            choose.setDisable(true);
            choose.setText("Reading resume...");

            Background.run(
                    () -> Services.resume().analyze(user.getId(), file.toPath()),
                    analysis -> {
                        choose.setDisable(false);
                        choose.setText(CHOOSE_TEXT);
                        showResults(user, analysis, results, error, onDone);
                    },
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        choose.setDisable(false);
                        choose.setText(CHOOSE_TEXT);
                    });
        });

        return card;
    }

    private static void showResults(User user, ResumeService.Analysis analysis,
                                    VBox results, Label error, Runnable onDone) {
        results.getChildren().clear();

        if (analysis.skills().isEmpty()) {
            results.getChildren().add(UiKit.subtext(
                    "No skills from our list were found in this resume. You can still add skills manually below."));
            return;
        }

        results.getChildren().add(UiKit.subtext("Found " + analysis.skills().size()
                + " skills. Tick the ones you want to add and set your own level. The suggested level only "
                + "reflects how often the skill appears in the resume, so please adjust it honestly - "
                + "companies see these levels."));

        List<Row> rows = new ArrayList<>();
        for (SkillExtractor.SuggestedSkill s : analysis.skills()) {
            Integer existing = analysis.current().get(s.name());

            CheckBox use = new CheckBox(s.displayName());
            use.setMinWidth(230);
            use.setSelected(existing == null); // skills already in the profile are not ticked by default

            ChoiceBox<Integer> level = new ChoiceBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5));
            level.setValue(existing != null ? existing : s.suggestedLevel());

            String note = "found " + s.mentions() + (s.mentions() == 1 ? " time" : " times")
                    + (existing != null ? "   |   already in your profile (level " + existing + ")" : "");
            HBox row = new HBox(12, use, new Label("Level"), level, UiKit.subtext(note));
            row.setAlignment(Pos.CENTER_LEFT);

            results.getChildren().add(row);
            rows.add(new Row(s, use, level));
        }

        Button add = UiKit.primaryButton("Add selected skills");
        add.setMaxWidth(220);
        add.setOnAction(e -> {
            Map<String, Integer> chosen = new LinkedHashMap<>();
            for (Row row : rows) {
                if (row.use().isSelected()) {
                    chosen.put(row.skill().name(), row.level().getValue());
                }
            }
            if (chosen.isEmpty()) {
                UiKit.showError(error, "Tick at least one skill");
                return;
            }

            UiKit.hideError(error);
            add.setDisable(true);
            Background.run(
                    () -> {
                        Services.student().setSkills(user.getId(), chosen);
                        return null;
                    },
                    done -> {
                        UiKit.infoAlert(chosen.size() + " skill(s) saved to your profile.");
                        onDone.run(); // reload the profile tab
                    },
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        add.setDisable(false);
                    });
        });
        results.getChildren().add(add);
    }
}