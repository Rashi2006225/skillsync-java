package com.skillsynch.ui;

import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.service.AdminManageService;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminStudentsTab extends AdminSearchTab<AdminManageService.StudentRow> {

    public AdminStudentsTab(User user) {
        super(user, "Students", "Search by name, roll number, email or branch", null);
    }

    @Override
    protected List<AdminManageService.StudentRow> fetch(String query, String filterValue) {
        return Services.adminManage().listStudents(user.getId(), query);
    }

    @Override
    protected Node card(AdminManageService.StudentRow row) {
        Student s = row.student();

        Label name = new Label(s.getName());
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");

        Button delete = new Button("Delete student");
        delete.setStyle("-fx-text-fill: #c62828;");
        delete.setOnAction(e -> {
            if (!confirm("Delete " + s.getName() + " permanently?\n\nThis removes the login account, profile, "
                    + "applications, offers and resume. It cannot be undone.")) {
                return;
            }
            delete.setDisable(true);
            Background.run(
                    () -> {
                        Services.adminManage().deleteStudent(user.getId(), s.getId());
                        return null;
                    },
                    done -> reload(),
                    ex -> {
                        UiKit.errorAlert(Background.message(ex));
                        delete.setDisable(false);
                    });
        });

        VBox box = UiKit.plainCard();
        box.getChildren().addAll(
                name,
                UiKit.subtext("Roll no " + s.getRollNo() + "  |  " + s.getBranch()
                        + "  |  Year " + s.getYear() + "  |  CGPA " + s.getCgpa()),
                UiKit.subtext("Email: " + row.email() + "  |  " + s.getSkills().size() + " skill(s)  |  Resume: "
                        + (s.getResumeFileId() != null ? "yes" : "no")
                        + "  |  " + row.applications() + " application(s)"),
                delete);
        return box;
    }
}
