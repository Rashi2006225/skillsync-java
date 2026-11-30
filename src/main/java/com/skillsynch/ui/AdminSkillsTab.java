package com.skillsynch.ui;

import com.skillsynch.model.User;
import com.skillsynch.service.AdminSkillService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AdminSkillsTab implements Reloadable {

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public AdminSkillsTab(User user) {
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
                () -> Services.adminSkill().listSkills(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(List<AdminSkillService.SkillUsage> skills) {
        // group by category, keeping the order of the list
        Map<String, List<AdminSkillService.SkillUsage>> byCategory = new LinkedHashMap<>();
        for (AdminSkillService.SkillUsage u : skills) {
            byCategory.computeIfAbsent(u.skill().category(), k -> new ArrayList<>()).add(u);
        }

        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Skills"));
        content.getChildren().add(buildAddCard(new ArrayList<>(byCategory.keySet())));
        content.getChildren().add(UiKit.subtext(skills.size() + " skill(s) in " + byCategory.size()
                + " categories. A skill can be deleted only when no student and no posting uses it."));

        for (Map.Entry<String, List<AdminSkillService.SkillUsage>> entry : byCategory.entrySet()) {
            VBox card = UiKit.plainCard();
            card.getChildren().add(UiKit.sectionTitle(entry.getKey()));
            for (AdminSkillService.SkillUsage usage : entry.getValue()) {
                card.getChildren().add(buildRow(usage));
            }
            content.getChildren().add(card);
        }
    }

    private VBox buildAddCard(List<String> categories) {
        VBox card = UiKit.plainCard();

        TextField name = UiKit.field("Skill name, for example Flutter");
        name.setPrefWidth(260);
        ComboBox<String> category = new ComboBox<>(FXCollections.observableArrayList(categories));
        category.setEditable(true);
        category.setPromptText("Category (pick or type a new one)");
        category.setPrefWidth(280);

        Label error = UiKit.errorLabel();
        Button add = UiKit.primaryButton("Add skill");
        add.setMaxWidth(160);
        add.setOnAction(e -> {
            UiKit.hideError(error);
            String nameText = name.getText();
            String categoryText = category.getEditor().getText();

            add.setDisable(true);
            Background.run(
                    () -> Services.adminSkill().addSkill(user.getId(), nameText, categoryText),
                    added -> {
                        UiKit.infoAlert("Added: " + added.displayName() + " (" + added.category() + ")");
                        reload();
                    },
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        add.setDisable(false);
                    });
        });

        HBox row = new HBox(10, name, category);
        row.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().addAll(
                UiKit.sectionTitle("Add a skill"),
                UiKit.subtext("Students can pick it and companies can require it as soon as it is added."),
                row, error, add);
        return card;
    }

    private HBox buildRow(AdminSkillService.SkillUsage usage) {
        Label name = new Label(usage.skill().displayName());
        name.setMinWidth(230);
        name.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        Label used = UiKit.subtext(usage.students() + " student(s)  |  " + usage.opportunities() + " posting(s)");

        Button delete = new Button("Delete");
        delete.setStyle("-fx-text-fill: #c62828;");
        delete.setDisable(usage.students() > 0 || usage.opportunities() > 0);
        delete.setOnAction(e -> {
            if (!confirm("Delete the skill '" + usage.skill().displayName() + "'?")) {
                return;
            }
            delete.setDisable(true);
            Background.run(
                    () -> {
                        Services.adminSkill().deleteSkill(user.getId(), usage.skill().name());
                        return null;
                    },
                    done -> reload(),
                    ex -> {
                        UiKit.errorAlert(Background.message(ex));
                        reload();
                    });
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(12, name, used, spacer, delete);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}
