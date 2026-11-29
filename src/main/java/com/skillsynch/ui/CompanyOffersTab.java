package com.skillsynch.ui;

import com.skillsynch.model.Offer;
import com.skillsynch.model.OfferStatus;
import com.skillsynch.model.User;
import com.skillsynch.service.OfferService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.List;

public class CompanyOffersTab implements Reloadable {

    private record Data(List<OfferService.SelectedCandidate> candidates, List<OfferService.CompanyOfferRow> offers) {
    }

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public CompanyOffersTab(User user) {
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
                () -> new Data(
                        Services.offer().listSelectedCandidates(user.getId()),
                        Services.offer().listCompanyOffers(user.getId())),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(Data data) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Offers"));
        content.getChildren().add(buildCreateCard(data.candidates()));

        content.getChildren().add(UiKit.sectionTitle("Offers made"));
        if (data.offers().isEmpty()) {
            content.getChildren().add(UiKit.subtext("No offers have been made yet."));
        }
        for (OfferService.CompanyOfferRow row : data.offers()) {
            content.getChildren().add(buildOfferCard(row));
        }
    }

    private VBox buildCreateCard(List<OfferService.SelectedCandidate> candidates) {
        VBox card = UiKit.plainCard();
        card.getChildren().add(UiKit.sectionTitle("Send an offer"));

        if (candidates.isEmpty()) {
            card.getChildren().add(UiKit.subtext("No selected candidates are waiting for an offer. "
                    + "Select a candidate from My Opportunities, View applicants first."));
            return card;
        }

        ChoiceBox<OfferService.SelectedCandidate> candidateBox =
                new ChoiceBox<>(FXCollections.observableArrayList(candidates));
        candidateBox.setPrefWidth(380);
        candidateBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(OfferService.SelectedCandidate item) {
                return item == null ? "" : item.studentName() + "  -  " + item.title();
            }

            @Override
            public OfferService.SelectedCandidate fromString(String text) {
                return null;
            }
        });

        DatePicker joining = new DatePicker();
        joining.setPromptText("Joining date");

        Label error = UiKit.errorLabel();
        Button send = UiKit.primaryButton("Send offer");
        send.setMaxWidth(200);
        send.setOnAction(e -> {
            UiKit.hideError(error);
            OfferService.SelectedCandidate chosen = candidateBox.getValue();
            LocalDate date = joining.getValue();
            if (chosen == null || date == null) {
                UiKit.showError(error, "Please select a candidate and a joining date");
                return;
            }

            send.setDisable(true);
            Background.run(
                    () -> Services.offer().createOffer(user.getId(), chosen.application().getId(), date),
                    created -> {
                        UiKit.infoAlert("Offer sent to " + chosen.studentName() + ".");
                        reload();
                    },
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        send.setDisable(false);
                    });
        });

        card.getChildren().addAll(
                UiKit.subtext("Only candidates you have marked as Selected appear here."),
                new HBox(12, candidateBox, joining), error, send);
        return card;
    }

    private VBox buildOfferCard(OfferService.CompanyOfferRow row) {
        Offer offer = row.offer();

        Label name = new Label(row.studentName());
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        Label badge = UiKit.badge(offer.getStatus().name(), statusColor(offer.getStatus()));
        HBox top = new HBox(12, name, badge);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                top,
                UiKit.subtext("Role: " + row.title()
                        + (row.studentEmail().isBlank() ? "" : "   |   Email: " + row.studentEmail())),
                UiKit.subtext("Joining date: " + offer.getJoiningDate()));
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