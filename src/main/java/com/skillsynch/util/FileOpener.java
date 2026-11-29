package com.skillsynch.util;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Helpers to show a downloaded file in the viewer the computer normally uses. */
public final class FileOpener {

    private FileOpener() {
    }

    /** A temporary file with the right extension (.pdf or .docx). It is deleted when the app closes. */
    public static Path tempFor(String originalName) {
        String extension = (originalName != null && originalName.toLowerCase().endsWith(".docx")) ? ".docx" : ".pdf";
        try {
            Path temp = Files.createTempFile("skillsynch-resume-", extension);
            temp.toFile().deleteOnExit();
            return temp;
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not create a temporary file.", e);
        }
    }

    public static void open(Path file) {
        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                throw new IllegalArgumentException("This computer cannot open files from the app. Use Download instead.");
            }
            Desktop.getDesktop().open(file.toFile());
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not open the file. Use Download instead.", e);
        }
    }
}