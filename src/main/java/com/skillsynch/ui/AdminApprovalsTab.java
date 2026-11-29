package com.skillsynch.ui;

import com.skillsynch.model.Company;
import com.skillsynch.model.User;
import com.skillsynch.service.AdminService;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AdminApprovalsTab implements Reloadable {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneId.systemDefault());

    private final User user;
    private final VBox content = new VBox(14);
    private final ScrollPane root;

    public AdminApprovalsTab(User user) {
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
                () -> Services.admin().listPendingCompanies(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(List<AdminService.PendingCompany> rows) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Companies waiting for approval"));
        content.getChildren().add(UiKit.subtext("Check the contact email and website before approving."));

        if (rows.isEmpty()) {
            content.getChildren().add(UiKit.subtext("No companies are waiting for approval."));
            return;
        }

        for (AdminService.PendingCompany row : rows) {
            Company company = row.company();

            Label name = new Label(company.getName());
            name.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");

            VBox card = UiKit.plainCard();
            card.getChildren().addAll(name, UiKit.subtext("Contact: " + row.email()));
            if (company.getWebsite() != null && !company.getWebsite().isBlank()) {
                card.getChildren().add(UiKit.subtext("Website: " + company.getWebsite()));
            }
            if (company.getDescription() != null && !company.getDescription().isBlank()) {
                card.getChildren().add(UiKit.subtext(company.getDescription()));
            }
            card.getChildren().add(UiKit.subtext("Registered on " + DATE.format(company.getCreatedAt())));

            Button approve = UiKit.primaryButton("Approve company");
            approve.setMaxWidth(200);
            approve.setOnAction(e -> {
                approve.setDisable(true);
                Background.run(
                        () -> {
                            Services.admin().approveCompany(user.getId(), company.getId());
                            return null;
                        },
                        done -> {
                            UiKit.infoAlert("Approved: " + company.getName());
                            reload();
                        },
                        ex -> {
                            UiKit.errorAlert(Background.message(ex));
                            approve.setDisable(false);
                        });
            });
            card.getChildren().add(approve);

            content.getChildren().add(card);
        }
    }
}