package com.skillsynch.ui;

import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.User;
import com.skillsynch.service.AdminManageService;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AdminApplicationsTab extends AdminSearchTab<AdminManageService.ApplicationRow> {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneId.systemDefault());

    public AdminApplicationsTab(User user) {
        super(user, "Applications", "Search by student, role or company", statusOptions());
    }

    private static List<String> statusOptions() {
        List<String> options = new ArrayList<>();
        options.add("All");
        for (ApplicationStatus status : ApplicationStatus.values()) {
            options.add(status.name());
        }
        return options;
    }

    @Override
    protected List<AdminManageService.ApplicationRow> fetch(String query, String filterValue) {
        return Services.adminManage().listApplications(user.getId(), query, filterValue);
    }

    @Override
    protected Node card(AdminManageService.ApplicationRow row) {
        Application a = row.application();

        Label name = new Label(row.studentName() + "  -  " + row.title());
        name.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label badge = UiKit.badge(a.getStatus().name().replace('_', ' '), statusColor(a.getStatus()));
        HBox top = new HBox(12, name, badge);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                top,
                UiKit.subtext("Company: " + row.companyName() + "  |  " + a.getMatchScore()
                        + "% match  |  Applied on " + DATE.format(a.getAppliedAt())));
        return box;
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
