package com.skillsynch.ui;

import com.skillsynch.model.Offer;
import com.skillsynch.model.OfferStatus;
import com.skillsynch.model.User;
import com.skillsynch.service.OfferService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class StudentOffersTab implements Reloadable {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneId.systemDefault());

    private final User user;
    private final VBox content = new VBox(14);
    private final ScrollPane root;

    public StudentOffersTab(User user) {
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
                () -> Services.offer().listStudentOffers(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(List<OfferService.StudentOfferRow> rows) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("My offers"));

        if (rows.isEmpty()) {
            content.getChildren().add(UiKit.subtext(
                    "You have not received any offers yet. An offer appears here when a company selects you and sends one."));
            return;
        }
        for (OfferService.StudentOfferRow row : rows) {
            content.getChildren().add(buildCard(row));
        }
    }

    private VBox buildCard(OfferService.StudentOfferRow row) {
        Offer offer = row.offer();

        Label title = new Label(row.title());
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label badge = UiKit.badge(offer.getStatus().name(), statusColor(offer.getStatus()));
        HBox titleRow = new HBox(12, title, badge);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                titleRow,
                UiKit.subtext("Company: " + row.companyName()),
                UiKit.subtext("Joining date: " + offer.getJoiningDate()
                        + "   |   Offered on " + DATE.format(offer.getCreatedAt())));

        if (offer.getStatus() == OfferStatus.PENDING) {
            Button accept = UiKit.primaryButton("Accept offer");
            accept.setMaxWidth(160);
            Button reject = new Button("Reject offer");
            reject.setStyle("-fx-text-fill: #c62828;");

            accept.setOnAction(e -> answer(row, true, accept, reject));
            reject.setOnAction(e -> answer(row, false, accept, reject));
            box.getChildren().add(new HBox(10, accept, reject));
        }
        return box;
    }

    private void answer(OfferService.StudentOfferRow row, boolean accept, Button acceptButton, Button rejectButton) {
        String verb = accept ? "Accept" : "Reject";
        if (!confirm(verb + " the offer from " + row.companyName() + " for " + row.title()
                + "? This cannot be undone.")) {
            return;
        }
        acceptButton.setDisable(true);
        rejectButton.setDisable(true);

        Background.run(
                () -> {
                    Services.offer().respond(user.getId(), row.offer().getId(), accept);
                    return null;
                },
                done -> reload(),
                ex -> {
                    UiKit.errorAlert(Background.message(ex));
                    reload();
                });
    }

    private static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    private static String statusColor(OfferStatus status) {
        return switch (status) {
            case PENDING -> "#ef6c00";
            case ACCEPTED -> "#2e7d32";
            case REJECTED -> "#c62828";
        };
    }
}
