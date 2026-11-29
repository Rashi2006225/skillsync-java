package com.skillsynch.ui;

import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.util.FileOpener;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Path;

/** "My resume" card on the student's profile tab: upload, view, download, replace, remove. */
public final class ResumeFileCard {

    private ResumeFileCard() {
    }

    public static VBox create(User user, Student student, Runnable onDone) {
        boolean has = student.getResumeFileId() != null;

        VBox card = UiKit.plainCard();
        card.getChildren().add(UiKit.sectionTitle("My resume"));
        card.getChildren().add(UiKit.subtext(has
                ? "Uploaded: " + student.getResumeFileName()
                + ". Companies you apply to can view it."
                : "No resume uploaded yet. Upload a PDF or DOCX (up to 5 MB). Companies you apply to can view it."));

        Label error = UiKit.errorLabel();

        Button upload = new Button(has ? "Replace resume" : "Upload resume");
        upload.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose your resume");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF or Word", "*.pdf", "*.docx"));
            File file = chooser.showOpenDialog(upload.getScene().getWindow());
            if (file == null) {
                return;
            }

            UiKit.hideError(error);
            upload.setDisable(true);
            upload.setText("Uploading...");
            Background.run(
                    () -> Services.resume().uploadResume(user.getId(), file.toPath()),
                    name -> onDone.run(),
                    ex -> {
                        UiKit.showError(error, Background.message(ex));
                        upload.setDisable(false);
                        upload.setText(has ? "Replace resume" : "Upload resume");
                    });
        });

        HBox buttons = new HBox(10, upload);

        if (has) {
            Button view = new Button("View");
            view.setOnAction(e -> {
                UiKit.hideError(error);
                view.setDisable(true);
                Background.run(
                        () -> {
                            Path temp = FileOpener.tempFor(student.getResumeFileName());
                            Services.resume().downloadMyResume(user.getId(), temp);
                            FileOpener.open(temp);
                            return null;
                        },
                        done -> view.setDisable(false),
                        ex -> {
                            UiKit.showError(error, Background.message(ex));
                            view.setDisable(false);
                        });
            });

            Button download = new Button("Download");
            download.setOnAction(e -> {
                FileChooser chooser = new FileChooser();
                chooser.setTitle("Save resume as");
                chooser.setInitialFileName(student.getResumeFileName());
                File target = chooser.showSaveDialog(download.getScene().getWindow());
                if (target == null) {
                    return;
                }

                UiKit.hideError(error);
                download.setDisable(true);
                Background.run(
                        () -> {
                            Services.resume().downloadMyResume(user.getId(), target.toPath());
                            return null;
                        },
                        done -> {
                            download.setDisable(false);
                            UiKit.infoAlert("Saved to " + target.getAbsolutePath());
                        },
                        ex -> {
                            UiKit.showError(error, Background.message(ex));
                            download.setDisable(false);
                        });
            });

            Button remove = new Button("Remove");
            remove.setStyle("-fx-text-fill: #c62828;");
            remove.setOnAction(e -> {
                if (!confirm("Remove your resume? Companies will no longer be able to view it.")) {
                    return;
                }
                remove.setDisable(true);
                Background.run(
                        () -> {
                            Services.resume().removeMyResume(user.getId());
                            return null;
                        },
                        done -> onDone.run(),
                        ex -> {
                            UiKit.showError(error, Background.message(ex));
                            remove.setDisable(false);
                        });
            });

            buttons.getChildren().addAll(view, download, remove);
        }

        card.getChildren().addAll(buttons, error);
        return card;
    }

    private static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}
