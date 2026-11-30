package com.skillsynch.ui;

import com.skillsynch.model.Company;
import com.skillsynch.model.User;
import com.skillsynch.service.AdminManageService;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminCompaniesTab extends AdminSearchTab<AdminManageService.CompanyRow> {

    public AdminCompaniesTab(User user) {
        super(user, "Companies", "Search by name, industry, website or email",
                List.of("All", "Approved", "Waiting"));
    }

    @Override
    protected List<AdminManageService.CompanyRow> fetch(String query, String filterValue) {
        return Services.adminManage().listCompanies(user.getId(), query, filterValue);
    }

    @Override
    protected Node card(AdminManageService.CompanyRow row) {
        Company c = row.company();

        Label name = new Label(c.getName());
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label badge = c.isApproved()
                ? UiKit.badge("APPROVED", "#2e7d32")
                : UiKit.badge("WAITING", "#ef6c00");
        HBox top = new HBox(12, name, badge);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox box = UiKit.plainCard();
        box.getChildren().add(top);
        if (c.getIndustry() != null && !c.getIndustry().isBlank()) {
            box.getChildren().add(UiKit.subtext("Industry: " + c.getIndustry()));
        }
        box.getChildren().add(UiKit.subtext("Email: " + row.email()
                + (c.getWebsite() == null || c.getWebsite().isBlank() ? "" : "  |  Website: " + c.getWebsite())
                + "  |  " + row.postings() + " posting(s)"));

        boolean approve = !c.isApproved();
        Button action = approve ? UiKit.primaryButton("Approve") : new Button("Revoke approval");
        if (approve) {
            action.setMaxWidth(160);
        } else {
            action.setStyle("-fx-text-fill: #c62828;");
        }
        action.setOnAction(e -> {
            if (!approve && !confirm("Revoke approval of " + c.getName()
                    + "? It will not be able to post new opportunities. Existing postings stay as they are.")) {
                return;
            }
            action.setDisable(true);
            Background.run(
                    () -> {
                        Services.adminManage().setCompanyApproved(user.getId(), c.getId(), approve);
                        return null;
                    },
                    done -> reload(),
                    ex -> {
                        UiKit.errorAlert(Background.message(ex));
                        action.setDisable(false);
                    });
        });
        box.getChildren().add(action);
        return box;
    }
}
