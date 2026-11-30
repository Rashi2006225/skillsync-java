package com.skillsynch.ui;

import com.skillsynch.model.Offer;
import com.skillsynch.model.OfferStatus;
import com.skillsynch.model.User;
import com.skillsynch.service.AdminManageService;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminOffersTab extends AdminSearchTab<AdminManageService.OfferRow> {

    public AdminOffersTab(User user) {
        super(user, "Offers", "Search by student, role or company",
                List.of("All", "PENDING", "ACCEPTED", "REJECTED"));
    }

    @Override
    protected List<AdminManageService.OfferRow> fetch(String query, String filterValue) {
        return Services.adminManage().listOffers(user.getId(), query, filterValue);
    }

    @Override
    protected Node card(AdminManageService.OfferRow row) {
        Offer offer = row.offer();

        Label name = new Label(row.studentName() + "  -  " + row.title());
        name.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label badge = UiKit.badge(offer.getStatus().name(), statusColor(offer.getStatus()));
        HBox top = new HBox(12, name, badge);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                top,
                UiKit.subtext("Company: " + row.companyName() + "  |  Joining date: " + offer.getJoiningDate()));
        return box;
    }

    private static String statusColor(OfferStatus status) {
        return switch (status) {
            case PENDING -> "#ef6c00";
            case ACCEPTED -> "#2e7d32";
            case REJECTED -> "#c62828";
        };
    }
}
