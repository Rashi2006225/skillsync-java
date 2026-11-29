package com.skillsynch.ui;

import com.skillsynch.model.Skill;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class StudentProfileTab implements Reloadable {

    private record ProfileData(Optional<Student> student, List<Skill> skills) {
    }

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public StudentProfileTab(User user) {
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
                () -> new ProfileData(
                        Services.student().getProfile(user.getId()),
                        Services.student().listSkills()),
                data -> {
                    content.getChildren().clear();
                    if (data.student().isPresent()) {
                        showProfile(data.student().get(), data.skills());
                    } else {
                        showCreateForm();
                    }
                },
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    // ---------------- create profile (first time) ----------------

    private void showCreateForm() {
        VBox card = UiKit.plainCard();
        card.setMaxWidth(440);

        TextField name = UiKit.field("Full name");
        TextField rollNo = UiKit.field("Roll number");
        TextField branch = UiKit.field("Branch, for example COE");
        ChoiceBox<Integer> year = new ChoiceBox<>(FXCollections.observableArrayList(1, 2, 3, 4));
        year.setValue(1);
        TextField cgpa = UiKit.field("CGPA, for example 8.5");
        Label error = UiKit.errorLabel();
        Button save = UiKit.primaryButton("Create profile");

        card.getChildren().addAll(
                UiKit.sectionTitle("Create your profile"),
                UiKit.subtext("You need a profile to see your matches and to apply."),
                name, rollNo, branch, new Label("Year"), year, cgpa, error, save);

        save.setOnAction(e -> {
            UiKit.hideError(error);

            double cgpaValue;
            try {
                cgpaValue = Double.parseDouble(cgpa.getText().trim());
            } catch (NumberFormatException nfe) {
                UiKit.showError(error, "CGPA must be a number, like 8.5");
                return;
            }

            String nameText = name.getText();
            String rollText = rollNo.getText();
            String branchText = branch.getText();
            int yearValue = year.getValue();

            save.setDisable(true);
            Background.run(
                    () -> Services.student().createProfile(
                            user.getId(), nameText, rollText, branchText, yearValue, cgpaValue),
                    created -> reload(),
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        save.setDisable(false);
                    });
        });

        content.getChildren().add(card);
    }

    // ---------------- profile page ----------------

    private void showProfile(Student student, List<Skill> allSkills) {
        Map<String, String> names = new HashMap<>();
        for (Skill skill : allSkills) {
            names.put(skill.name(), skill.displayName());
        }

        VBox info = UiKit.plainCard();
        showSummary(info, student);

        // --- current skills ---
        VBox skillsCard = UiKit.plainCard();
        skillsCard.getChildren().add(UiKit.sectionTitle("My skills"));
        if (student.getSkills().isEmpty()) {
            skillsCard.getChildren().add(UiKit.subtext("No skills yet. Add your first skill below."));
        }
        for (SkillEntry entry : student.getSkills()) {
            Label skillName = new Label(names.getOrDefault(entry.name(), entry.name()));
            skillName.setMinWidth(200);
            skillName.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

            Label dots = new Label("\u25CF".repeat(entry.level()) + "\u25CB".repeat(5 - entry.level()));
            dots.setStyle("-fx-text-fill: #3b5bdb; -fx-font-size: 14px;");

            Label levelText = UiKit.subtext("Level " + entry.level() + " of 5");

            Button remove = new Button("Remove");
            remove.setOnAction(e -> Background.run(
                    () -> {
                        Services.student().removeSkill(user.getId(), entry.name());
                        return null;
                    },
                    done -> reload(),
                    ex -> UiKit.errorAlert(Background.message(ex))));

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox row = new HBox(12, skillName, dots, levelText, spacer, remove);
            row.setAlignment(Pos.CENTER_LEFT);
            skillsCard.getChildren().add(row);
        }

        // --- add / update a skill ---
        VBox addCard = UiKit.plainCard();
        ChoiceBox<Skill> skillBox = new ChoiceBox<>(FXCollections.observableArrayList(allSkills));
        skillBox.setPrefWidth(320);
        skillBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Skill skill) {
                return skill == null ? "" : skill.displayName() + "  (" + skill.category() + ")";
            }

            @Override
            public Skill fromString(String text) {
                return null;
            }
        });
        ChoiceBox<Integer> levelBox = new ChoiceBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5));
        levelBox.setValue(3);

        HBox pickRow = new HBox(12, skillBox, new Label("Level"), levelBox);
        pickRow.setAlignment(Pos.CENTER_LEFT);

        Label error = UiKit.errorLabel();
        Button add = UiKit.primaryButton("Add / update skill");
        add.setMaxWidth(220);
        add.setOnAction(e -> {
            UiKit.hideError(error);
            Skill chosen = skillBox.getValue();
            if (chosen == null) {
                UiKit.showError(error, "Pick a skill first");
                return;
            }
            int level = levelBox.getValue();

            add.setDisable(true);
            Background.run(
                    () -> {
                        Services.student().setSkill(user.getId(), chosen.name(), level);
                        return null;
                    },
                    done -> reload(),
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        add.setDisable(false);
                    });
        });

        addCard.getChildren().addAll(
                UiKit.sectionTitle("Add a skill"),
                UiKit.subtext("Level 1 = beginner, 5 = expert. Adding a skill you already have updates its level."),
                pickRow, error, add);

        content.getChildren().addAll(info, skillsCard,
                ResumeFileCard.create(user, student, this::reload),
                ResumeImportCard.create(user, this::reload),
                addCard);
    }

    /** Name, details and an Edit button. The same card turns into a form when Edit is pressed. */
    private void showSummary(VBox info, Student student) {
        Button edit = new Button("Edit profile");
        edit.setOnAction(e -> showEditForm(info, student));

        Label name = UiKit.sectionTitle(student.getName());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, name, spacer, edit);
        top.setAlignment(Pos.CENTER_LEFT);

        info.getChildren().setAll(
                top,
                UiKit.subtext("Roll no: " + student.getRollNo()
                        + "   |   Branch: " + student.getBranch()
                        + "   |   Year: " + student.getYear()
                        + "   |   CGPA: " + student.getCgpa()),
                UiKit.subtext("Login email: " + user.getEmail()));
    }

    private void showEditForm(VBox info, Student student) {
        TextField name = UiKit.field("Full name");
        name.setText(student.getName());
        TextField rollNo = UiKit.field("Roll number");
        rollNo.setText(student.getRollNo());
        TextField branch = UiKit.field("Branch");
        branch.setText(student.getBranch());
        ChoiceBox<Integer> year = new ChoiceBox<>(FXCollections.observableArrayList(1, 2, 3, 4));
        year.setValue(student.getYear());
        TextField cgpa = UiKit.field("CGPA");
        cgpa.setText(String.valueOf(student.getCgpa()));

        Label error = UiKit.errorLabel();
        Button save = UiKit.primaryButton("Save changes");
        save.setMaxWidth(180);
        Button cancel = new Button("Cancel");
        cancel.setOnAction(e -> showSummary(info, student));

        save.setOnAction(e -> {
            UiKit.hideError(error);

            double cgpaValue;
            try {
                cgpaValue = Double.parseDouble(cgpa.getText().trim());
            } catch (NumberFormatException nfe) {
                UiKit.showError(error, "CGPA must be a number, like 8.5");
                return;
            }

            String nameText = name.getText();
            String rollText = rollNo.getText();
            String branchText = branch.getText();
            int yearValue = year.getValue();

            save.setDisable(true);
            Background.run(
                    () -> {
                        Services.student().updateProfile(user.getId(), nameText, rollText,
                                branchText, yearValue, cgpaValue);
                        return null;
                    },
                    done -> reload(),
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        save.setDisable(false);
                    });
        });

        info.getChildren().setAll(
                UiKit.sectionTitle("Edit profile"),
                UiKit.subtext("Your login email cannot be changed. Applications you already made keep their "
                        + "original match score; new applications use the updated details."),
                name, rollNo, branch, new Label("Year"), year, cgpa, error,
                new HBox(10, save, cancel));
    }
}