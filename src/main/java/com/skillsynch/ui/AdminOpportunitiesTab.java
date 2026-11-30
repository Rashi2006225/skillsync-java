package com.skillsynch.ui;

import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.User;
import com.skillsynch.service.AdminManageService;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminOpportunitiesTab extends AdminSearchTab<AdminManageService.OpportunityRow> {

    public AdminOpportunitiesTab(User user) {
        super(user, "Opportunities", "Search by title or company",
                List.of("All", "PENDING", "OPEN", "REJECTED", "CLOSED"));
    }

    @Override
    protected List<AdminManageService.OpportunityRow> fetch(String query, String filterValue) {
        return Services.adminManage().listOpportunities(user.getId(), query, filterValue);
    }

    @Override
    protected Node card(AdminManageService.OpportunityRow row) {
        Opportunity o = row.opportunity();

        Label title = new Label(o.getTitle());
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label badge = UiKit.badge(o.getStatus().name(), statusColor(o.getStatus()));
        HBox top = new HBox(12, title, badge);
        top.setAlignment(Pos.CENTER_LEFT);

        String deadline = o.getDeadline() == null ? "No deadline" : "Apply by " + o.getDeadline();

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                top,
                UiKit.subtext("Company: " + row.companyName() + "  |  " + o.getType()
                        + "  |  " + o.getPositions() + " position(s)  |  " + deadline),
                UiKit.subtext(row.applications() + " application(s)  |  " + row.offers() + " offer(s)"));

        if (o.getStatus() == OpportunityStatus.OPEN || o.getStatus() == OpportunityStatus.CLOSED) {
            boolean reopen = o.getStatus() == OpportunityStatus.CLOSED;
            Button action = new Button(reopen ? "Reopen" : "Close");
            if (!reopen) {
                action.setStyle("-fx-text-fill: #c62828;");
            }
            action.setOnAction(e -> {
                if (!reopen && !confirm("Close '" + o.getTitle() + "'? Students will no longer see it.")) {
                    return;
                }
                action.setDisable(true);
                Background.run(
                        () -> {
                            Services.adminManage().setOpportunityOpen(user.getId(), o.getId(), reopen);
                            return null;
                        },
                        done -> reload(),
                        ex -> {
                            UiKit.errorAlert(Background.message(ex));
                            action.setDisable(false);
                        });
            });
            box.getChildren().add(action);
        } else if (o.getStatus() == OpportunityStatus.PENDING) {
            box.getChildren().add(UiKit.subtext("Waiting for a decision in the Approve Postings tab."));
        }
        return box;
    }

    private static String statusColor(OpportunityStatus status) {
        return switch (status) {
            case OPEN -> "#2e7d32";
            case PENDING -> "#ef6c00";
            case REJECTED -> "#c62828";
            case CLOSED -> "#6b7280";
        };
    }
}
