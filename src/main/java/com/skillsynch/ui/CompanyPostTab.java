package com.skillsynch.ui;

import com.skillsynch.model.Company;
import com.skillsynch.model.OpportunityType;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.Skill;
import com.skillsynch.model.User;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CompanyPostTab implements Reloadable {

    private record FormData(Optional<Company> company, List<Skill> skills) {
    }

    private record SkillRow(ChoiceBox<Skill> skill, ChoiceBox<Integer> level,
                            ChoiceBox<Integer> weight, CheckBox mustHave, HBox node) {
    }

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;
    private final List<SkillRow> rows = new ArrayList<>();

    public CompanyPostTab(User user) {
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
                () -> new FormData(
                        Services.company().getProfile(user.getId()),
                        Services.student().listSkills()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(FormData data) {
        content.getChildren().clear();
        rows.clear();

        if (data.company().isEmpty()) {
            content.getChildren().add(UiKit.subtext(
                    "Create your company profile first (Company Profile tab)."));
            return;
        }
        if (!data.company().get().isApproved()) {
            content.getChildren().add(UiKit.subtext(
                    "Your company is waiting for admin approval. You can post opportunities once it is approved."));
            return;
        }
        buildForm(data.skills());
    }

    private void buildForm(List<Skill> allSkills) {
        VBox card = UiKit.plainCard();

        TextField title = UiKit.field("Title, for example Backend Intern");
        TextArea description = new TextArea();
        description.setPromptText("What will the student work on?");
        description.setPrefRowCount(3);
        description.setWrapText(true);

        ChoiceBox<OpportunityType> type =
                new ChoiceBox<>(FXCollections.observableArrayList(OpportunityType.values()));
        type.setValue(OpportunityType.INTERNSHIP);

        TextField positions = UiKit.field("Number of positions (empty = 1)");
        TextField minCgpa = UiKit.field("Minimum CGPA (leave empty for no minimum)");
        TextField branches = UiKit.field("Allowed branches, comma separated, for example COE, COPC (empty = all)");
        DatePicker deadline = new DatePicker();
        deadline.setPromptText("Deadline (optional)");

        VBox skillRows = new VBox(8);
        Button addSkill = new Button("+ Add required skill");
        addSkill.setOnAction(e -> addSkillRow(skillRows, allSkills));
        addSkillRow(skillRows, allSkills); // start with one row

        Label error = UiKit.errorLabel();
        Button post = UiKit.primaryButton("Submit for approval");
        post.setMaxWidth(220);

        card.getChildren().addAll(
                UiKit.sectionTitle("Post an opportunity"),
                UiKit.subtext("A new posting is reviewed by an admin. Students can see it only after it is approved."),
                title, description, new Label("Type"), type, positions, minCgpa, branches, deadline,
                UiKit.sectionTitle("Required skills"),
                UiKit.subtext("Level = how good the student should be (1 to 5). "
                        + "Importance = how much this skill counts in the match score (1 to 5). "
                        + "Must have = students who do not have the skill at all cannot apply."),
                skillRows, addSkill, error, post);

        post.setOnAction(e -> {
            UiKit.hideError(error);

            int positionsValue;
            String positionsText = positions.getText().trim();
            if (positionsText.isEmpty()) {
                positionsValue = 1;
            } else {
                try {
                    positionsValue = Integer.parseInt(positionsText);
                } catch (NumberFormatException nfe) {
                    UiKit.showError(error, "Positions must be a whole number, like 3");
                    return;
                }
            }

            String cgpaText = minCgpa.getText().trim();
            double parsedCgpa;
            if (cgpaText.isEmpty()) {
                parsedCgpa = 0;
            } else {
                try {
                    parsedCgpa = Double.parseDouble(cgpaText);
                } catch (NumberFormatException nfe) {
                    UiKit.showError(error, "Minimum CGPA must be a number, like 7.5");
                    return;
                }
            }
            double minCgpaValue = parsedCgpa;

            List<RequiredSkill> required = new ArrayList<>();
            for (SkillRow row : rows) {
                Skill chosen = row.skill().getValue();
                if (chosen == null) {
                    UiKit.showError(error, "Pick a skill in every row (or remove the empty row)");
                    return;
                }
                required.add(new RequiredSkill(chosen.name(), row.level().getValue(),
                        row.weight().getValue(), row.mustHave().isSelected()));
            }

            List<String> branchList = new ArrayList<>();
            for (String b : branches.getText().split(",")) {
                if (!b.isBlank()) {
                    branchList.add(b.trim());
                }
            }

            String titleText = title.getText();
            String descriptionText = description.getText();
            OpportunityType typeValue = type.getValue();
            LocalDate deadlineValue = deadline.getValue();

            post.setDisable(true);
            Background.run(
                    () -> Services.opportunity().post(user.getId(), titleText, descriptionText,
                            typeValue, minCgpaValue, branchList, required, deadlineValue, positionsValue),
                    posted -> {
                        UiKit.infoAlert("Submitted for admin approval: " + posted.getTitle()
                                + ".\nIt becomes visible to students once it is approved.");
                        reload();
                    },
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        post.setDisable(false);
                    });
        });

        content.getChildren().add(card);
    }

    private void addSkillRow(VBox skillRows, List<Skill> allSkills) {
        ChoiceBox<Skill> skill = new ChoiceBox<>(FXCollections.observableArrayList(allSkills));
        skill.setPrefWidth(220);
        skill.setConverter(new StringConverter<>() {
            @Override
            public String toString(Skill item) {
                return item == null ? "" : item.displayName();
            }

            @Override
            public Skill fromString(String text) {
                return null;
            }
        });

        ChoiceBox<Integer> level = new ChoiceBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5));
        level.setValue(3);
        ChoiceBox<Integer> weight = new ChoiceBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5));
        weight.setValue(3);
        CheckBox mustHave = new CheckBox("Must have");
        Button remove = new Button("Remove");

        HBox node = new HBox(10, skill, new Label("Level"), level,
                new Label("Importance"), weight, mustHave, remove);
        node.setAlignment(Pos.CENTER_LEFT);

        SkillRow row = new SkillRow(skill, level, weight, mustHave, node);
        remove.setOnAction(e -> {
            rows.remove(row);
            skillRows.getChildren().remove(node);
        });

        rows.add(row);
        skillRows.getChildren().add(node);
    }
}