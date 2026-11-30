package com.skillsynch.ui;

import com.skillsynch.model.User;
import com.skillsynch.service.ReportService;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminReportsTab implements Reloadable {

    private final User user;
    private final VBox content = new VBox(16);
    private final ScrollPane root;

    public AdminReportsTab(User user) {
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
                () -> Services.report().placementReport(user.getId()),
                this::show,
                ex -> content.getChildren().setAll(UiKit.subtext(Background.message(ex))));
    }

    private void show(ReportService.Report r) {
        content.getChildren().clear();
        content.getChildren().add(UiKit.sectionTitle("Placement reports"));
        content.getChildren().add(UiKit.subtext(
                "A student counts as placed when at least one offer is accepted."));

        long rate = r.students() == 0 ? 0 : Math.round(r.studentsPlaced() * 100.0 / r.students());
        FlowPane tiles = new FlowPane(14, 14);
        tiles.getChildren().addAll(
                UiKit.tile("Students", r.students()),
                UiKit.tile("Applied at least once", r.studentsApplied()),
                UiKit.tile("Placed students", r.studentsPlaced()),
                UiKit.tile("Placement rate (%)", rate),
                UiKit.tile("Companies", r.companies()),
                UiKit.tile("Approved companies", r.approvedCompanies()),
                UiKit.tile("Open positions", r.openPositions()));
        content.getChildren().add(tiles);
        content.getChildren().add(UiKit.subtext(r.studentsPlaced() == 0
                ? "Average CGPA of placed students: no one is placed yet"
                : "Average CGPA of placed students: " + r.averageCgpaPlaced()));

        content.getChildren().add(table("Applications by status", new String[]{"Status", "Applications"},
                statusRows(r.applicationsByStatus())));
        content.getChildren().add(table("Offers by status", new String[]{"Status", "Offers"},
                statusRows(r.offersByStatus())));
        content.getChildren().add(table("Opportunities by status", new String[]{"Status", "Opportunities"},
                statusRows(r.opportunitiesByStatus())));

        List<String[]> branchRows = new ArrayList<>();
        for (ReportService.BranchRow b : r.branches()) {
            long branchRate = b.students() == 0 ? 0 : Math.round(b.placed() * 100.0 / b.students());
            branchRows.add(new String[]{b.branch(), String.valueOf(b.students()),
                    String.valueOf(b.placed()), branchRate + "%"});
        }
        content.getChildren().add(table("Branch-wise placement",
                new String[]{"Branch", "Students", "Placed", "Placement rate"}, branchRows));

        List<String[]> companyRows = new ArrayList<>();
        for (ReportService.CompanyStat c : r.companyStats()) {
            companyRows.add(new String[]{c.company(), String.valueOf(c.postings()),
                    String.valueOf(c.applications()), String.valueOf(c.offers()), String.valueOf(c.accepted())});
        }
        content.getChildren().add(table("Company-wise",
                new String[]{"Company", "Postings", "Applications", "Offers", "Accepted"}, companyRows));
    }

    private static <E extends Enum<E>> List<String[]> statusRows(Map<E, Long> counts) {
        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<E, Long> e : counts.entrySet()) {
            rows.add(new String[]{e.getKey().name().replace('_', ' '), String.valueOf(e.getValue())});
        }
        return rows;
    }

    private static VBox table(String title, String[] headers, List<String[]> rows) {
        GridPane grid = new GridPane();
        grid.setHgap(36);
        grid.setVgap(6);

        for (int c = 0; c < headers.length; c++) {
            Label head = new Label(headers[c]);
            head.setStyle("-fx-font-weight: bold; -fx-text-fill: #1f2a44;");
            grid.add(head, c, 0);
        }
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < headers.length; c++) {
                grid.add(new Label(rows.get(r)[c]), c, r + 1);
            }
        }

        VBox box = UiKit.plainCard();
        box.getChildren().add(UiKit.sectionTitle(title));
        if (rows.isEmpty()) {
            box.getChildren().add(UiKit.subtext("No data yet."));
        } else {
            box.getChildren().add(grid);
        }
        return box;
    }
}
