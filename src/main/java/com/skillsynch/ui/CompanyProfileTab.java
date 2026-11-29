package com.skillsynch.ui;

import com.skillsynch.model.Company;
import com.skillsynch.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class CompanyProfileTab implements Reloadable {

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public CompanyProfileTab(User user) {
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
                () -> Services.company().getProfile(user.getId()),
                profile -> {
                    content.getChildren().clear();
                    if (profile.isPresent()) {
                        VBox card = UiKit.plainCard();
                        showSummary(card, profile.get());
                        content.getChildren().add(card);
                    } else {
                        showCreateForm();
                    }
                },
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    // ---------------- first time ----------------

    private void showCreateForm() {
        VBox card = UiKit.plainCard();
        card.setMaxWidth(480);

        TextField name = UiKit.field("Company name");
        TextField industry = UiKit.field("Industry, for example Software (optional)");
        TextField website = UiKit.field("Website (optional)");
        TextArea about = new TextArea();
        about.setPromptText("About the company (optional)");
        about.setPrefRowCount(3);
        about.setWrapText(true);
        Label error = UiKit.errorLabel();
        Button save = UiKit.primaryButton("Create company profile");

        card.getChildren().addAll(
                UiKit.sectionTitle("Create your company profile"),
                UiKit.subtext("An admin must approve your company before you can post opportunities."),
                name, industry, website, about, error, save);

        save.setOnAction(e -> {
            UiKit.hideError(error);
            String nameText = name.getText();
            String industryText = industry.getText();
            String websiteText = website.getText();
            String aboutText = about.getText();

            save.setDisable(true);
            Background.run(
                    () -> Services.company().createProfile(user.getId(), nameText, industryText,
                            websiteText, aboutText),
                    created -> reload(),
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        save.setDisable(false);
                    });
        });

        content.getChildren().add(card);
    }

    // ---------------- view and edit ----------------

    private void showSummary(VBox card, Company company) {
        Button edit = new Button("Edit profile");
        edit.setOnAction(e -> showEditForm(card, company));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, UiKit.sectionTitle(company.getName()), spacer, edit);
        top.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().setAll(top);
        if (company.getIndustry() != null && !company.getIndustry().isBlank()) {
            card.getChildren().add(UiKit.subtext("Industry: " + company.getIndustry()));
        }
        if (company.getWebsite() != null && !company.getWebsite().isBlank()) {
            card.getChildren().add(UiKit.subtext("Website: " + company.getWebsite()));
        }
        if (company.getDescription() != null && !company.getDescription().isBlank()) {
            card.getChildren().add(UiKit.subtext(company.getDescription()));
        }
        card.getChildren().add(UiKit.subtext("Login email: " + user.getEmail()));

        if (company.isApproved()) {
            card.getChildren().add(UiKit.badge("APPROVED", "#2e7d32"));
        } else {
            card.getChildren().add(UiKit.badge("WAITING FOR ADMIN APPROVAL", "#ef6c00"));
            card.getChildren().add(UiKit.subtext(
                    "You can post opportunities once an admin approves your company."));
        }
    }

    private void showEditForm(VBox card, Company company) {
        TextField name = UiKit.field("Company name");
        name.setText(company.getName());
        TextField industry = UiKit.field("Industry");
        industry.setText(company.getIndustry() == null ? "" : company.getIndustry());
        TextField website = UiKit.field("Website");
        website.setText(company.getWebsite() == null ? "" : company.getWebsite());
        TextArea about = new TextArea(company.getDescription() == null ? "" : company.getDescription());
        about.setPrefRowCount(3);
        about.setWrapText(true);

        Label error = UiKit.errorLabel();
        Button save = UiKit.primaryButton("Save changes");
        save.setMaxWidth(180);
        Button cancel = new Button("Cancel");
        cancel.setOnAction(e -> showSummary(card, company));

        save.setOnAction(e -> {
            UiKit.hideError(error);
            String nameText = name.getText();
            String industryText = industry.getText();
            String websiteText = website.getText();
            String aboutText = about.getText();

            save.setDisable(true);
            Background.run(
                    () -> {
                        Services.company().updateProfile(user.getId(), nameText, industryText,
                                websiteText, aboutText);
                        return null;
                    },
                    done -> reload(),
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        save.setDisable(false);
                    });
        });

        card.getChildren().setAll(
                UiKit.sectionTitle("Edit company profile"),
                UiKit.subtext("Editing does not change your approval status."),
                name, industry, website, about, error, new HBox(10, save, cancel));
    }
}