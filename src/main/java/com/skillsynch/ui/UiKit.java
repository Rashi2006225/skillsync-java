package com.skillsynch.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Small helpers so every screen looks the same. */
public final class UiKit {

    private UiKit() {
    }

    public static Label heading(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        return l;
    }

    public static Label sectionTitle(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");
        return l;
    }

    public static Label subtext(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setStyle("-fx-font-size: 13px; -fx-text-fill: #6b7280;");
        return l;
    }

    public static Label badge(String text, String color) {
        Label l = new Label(text);
        l.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white; -fx-padding: 3 10;"
                + "-fx-background-radius: 10; -fx-font-size: 12px; -fx-font-weight: bold;");
        return l;
    }

    public static Label errorLabel() {
        Label l = new Label();
        l.setWrapText(true);
        l.setStyle("-fx-text-fill: #c62828; -fx-font-size: 13px;");
        l.setVisible(false);
        l.setManaged(false); // takes no space until an error is shown
        return l;
    }

    public static void showError(Label l, String message) {
        l.setText(message);
        l.setVisible(true);
        l.setManaged(true);
    }

    public static void hideError(Label l) {
        l.setVisible(false);
        l.setManaged(false);
    }

    public static void errorAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static void infoAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.setStyle("-fx-font-size: 14px; -fx-padding: 9;");
        return f;
    }

    public static PasswordField passwordField(String prompt) {
        PasswordField f = new PasswordField();
        f.setPromptText(prompt);
        f.setStyle("-fx-font-size: 14px; -fx-padding: 9;");
        return f;
    }

    public static Button primaryButton(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #3b5bdb; -fx-text-fill: white; -fx-font-size: 14px;"
                + "-fx-font-weight: bold; -fx-padding: 10 16; -fx-background-radius: 6; -fx-cursor: hand;");
        return b;
    }

    /** A white card in the middle of a light-grey screen (login, signup). */
    public static Parent centeredCard(Node... children) {
        VBox card = new VBox(14, children);
        card.setPadding(new Insets(32));
        card.setMaxSize(380, Region.USE_PREF_SIZE);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 18, 0, 0, 4);");

        StackPane root = new StackPane(card);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f4f6fb;");
        return root;
    }

    /** A white card used inside dashboards. */
    public static VBox plainCard() {
        VBox card = new VBox(8);
        card.setPadding(new Insets(16));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 10;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 2);");
        return card;
    }

    /** Scrollable page area: content is centered and at most 820 px wide. */
    public static ScrollPane scrollPage(VBox content) {
        content.setMaxWidth(820);

        VBox holder = new VBox(content);
        holder.setAlignment(Pos.TOP_CENTER);
        holder.setStyle("-fx-background-color: #f4f6fb;");

        ScrollPane scroll = new ScrollPane(holder);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #f4f6fb; -fx-background-color: #f4f6fb;");
        return scroll;
    }
    /** A big number with a caption, used on the dashboard home screens. */
    public static VBox tile(String caption, long value) {
        Label number = new Label(String.valueOf(value));
        number.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #3b5bdb;");

        VBox box = plainCard();
        box.setPrefWidth(190);
        box.getChildren().addAll(number, subtext(caption));
        return box;
    }
}