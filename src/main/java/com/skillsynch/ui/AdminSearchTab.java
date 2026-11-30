package com.skillsynch.ui;

import com.skillsynch.model.User;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Base for the admin tabs that show a searchable list. A subclass says what to load and how one row looks. */
public abstract class AdminSearchTab<T> implements Reloadable {

    protected final User user;
    private final VBox content = new VBox(14);
    private final VBox results = new VBox(12);
    private final TextField search = UiKit.field("");
    private final ChoiceBox<String> filter;
    private final ScrollPane root;

    /** filterOptions = null means no filter drop-down; otherwise the first option is the default. */
    protected AdminSearchTab(User user, String title, String searchPrompt, List<String> filterOptions) {
        this.user = user;
        content.setPadding(new Insets(20));

        search.setPromptText(searchPrompt);
        search.setPrefWidth(340);
        search.setOnAction(e -> reload());

        Button go = new Button("Search");
        go.setOnAction(e -> reload());

        HBox bar = new HBox(10, search);
        bar.setAlignment(Pos.CENTER_LEFT);

        if (filterOptions == null) {
            filter = null;
        } else {
            filter = new ChoiceBox<>(FXCollections.observableArrayList(filterOptions));
            filter.setValue(filterOptions.get(0));
            filter.valueProperty().addListener((obs, oldValue, value) -> reload());
            bar.getChildren().add(filter);
        }
        bar.getChildren().add(go);

        content.getChildren().addAll(UiKit.sectionTitle(title), bar, results);
        root = UiKit.scrollPage(content);
    }

    public Node root() {
        return root;
    }

    /** Runs on a worker thread. */
    protected abstract List<T> fetch(String query, String filterValue);

    /** Runs on the UI thread. Builds the card of one row. */
    protected abstract Node card(T item);

    @Override
    public void reload() {
        String query = search.getText() == null ? "" : search.getText().trim();
        String filterValue = filter == null ? "All" : filter.getValue();

        results.getChildren().setAll(UiKit.subtext("Loading..."));
        Background.run(
                () -> fetch(query, filterValue),
                this::render,
                ex -> results.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void render(List<T> items) {
        results.getChildren().clear();
        results.getChildren().add(UiKit.subtext(items.size() + " result(s)"));
        for (T item : items) {
            results.getChildren().add(card(item));
        }
    }

    protected static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}