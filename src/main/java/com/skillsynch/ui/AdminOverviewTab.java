package com.skillsynch.ui;

import com.skillsynch.model.User;
import com.skillsynch.service.AdminService;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public class AdminOverviewTab implements Reloadable {

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public AdminOverviewTab(User user) {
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
                () -> Services.admin().getStats(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(AdminService.Stats stats) {
        FlowPane tiles = new FlowPane(14, 14);
        tiles.getChildren().addAll(
                tile("Students", stats.students()),
                tile("Companies", stats.companies()),
                tile("Waiting for approval", stats.pendingCompanies()),
                tile("Opportunities", stats.opportunities()),
                tile("Open opportunities", stats.openOpportunities()),
                tile("Applications", stats.applications()),
                tile("Offers accepted", stats.offersAccepted()));

        content.getChildren().setAll(UiKit.sectionTitle("Platform overview"), tiles);
    }

    private static VBox tile(String label, long value) {
        Label number = new Label(String.valueOf(value));
        number.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #3b5bdb;");

        VBox box = UiKit.plainCard();
        box.setPrefWidth(190);
        box.getChildren().addAll(number, UiKit.subtext(label));
        return box;
    }
}