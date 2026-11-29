package com.skillsynch.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Reads the plain text out of a resume file (PDF, DOCX or TXT). The file is only read, never copied or stored. */
public final class ResumeTextExtractor {

    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final int MAX_XML_BYTES = 20 * 1024 * 1024;

    private ResumeTextExtractor() {
    }

    /** Throws IllegalArgumentException with a message that can be shown to the user. */
    public static String extract(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        try {
            if (Files.size(file) > MAX_FILE_BYTES) {
                throw new IllegalArgumentException("The file is too large (maximum 5 MB)");
            }

            String text;
            if (name.endsWith(".pdf")) {
                text = readPdf(file);
            } else if (name.endsWith(".docx")) {
                text = readDocx(file);
            } else if (name.endsWith(".txt")) {
                text = Files.readString(file, StandardCharsets.UTF_8);
            } else {
                throw new IllegalArgumentException("Please choose a PDF, DOCX or TXT file");
            }

            if (text.isBlank()) {
                throw new IllegalArgumentException(
                        "No text could be read from this file. Scanned (image-only) resumes are not supported.");
            }
            return text;

        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Could not read this file. Make sure it is a valid document without a password.", e);
        }
    }

    private static String readPdf(Path file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }

    /** A DOCX is a zip file; the text is inside word/document.xml. */
    private static String readDocx(Path file) throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipEntry entry = zip.getEntry("word/document.xml");
            if (entry == null) {
                throw new IllegalArgumentException("This is not a valid DOCX file");
            }
            String xml;
            try (InputStream in = zip.getInputStream(entry)) {
                xml = new String(in.readNBytes(MAX_XML_BYTES), StandardCharsets.UTF_8);
            }
            xml = xml.replace("</w:p>", "\n")
                    .replace("<w:tab/>", " ")
                    .replaceAll("<w:br[^>]*/>", "\n")
                    .replaceAll("<[^>]+>", "");
            return xml.replace("&lt;", "<").replace("&gt;", ">")
                    .replace("&quot;", "\"").replace("&apos;", "'")
                    .replace("&amp;", "&");
        }
    }
}