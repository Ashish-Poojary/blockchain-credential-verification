package com.studentcertificate.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.ImageIO;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.awt.image.BufferedImage;

@Service
public class HashService {

    @Value("${certificates.path:${storage.certificates.path:C:/certificates}}")
    private String certificatesPath;

    // Calculate SHA-256 hash of a file
    public String calculateFileHash(String filePath) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (FileInputStream fis = new FileInputStream(filePath)) {
                byte[] byteArray = new byte[1024];
                int bytesCount;
                while ((bytesCount = fis.read(byteArray)) != -1) {
                    digest.update(byteArray, 0, bytesCount);
                }
            }
            byte[] bytes = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (IOException | java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException("Error calculating hash: " + e.getMessage());
        }
    }

    // Calculate SHA-256 hash from byte array
    public String calculateHash(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException("Error calculating hash: " + e.getMessage());
        }
    }

    // Save the uploaded PDF, generate a JPG preview, and return the PDF hash
    public String pdfToJpg(MultipartFile file, String usn) throws IOException {
        try {
            Path certificateDirectory = Paths.get(certificatesPath);
            Files.createDirectories(certificateDirectory);

            com.studentcertificate.service.StorageService.validateUsn(usn);
            Path pdfPath = certificateDirectory.resolve(usn + ".pdf");
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, pdfPath, StandardCopyOption.REPLACE_EXISTING);
            }

            String hash = calculateFileHash(pdfPath.toString());
            renderPreview(pdfPath, certificateDirectory.resolve(usn + ".jpg"));
            return hash;
        } catch (IOException e) {
            throw new IOException("Error processing PDF: " + e.getMessage());
        }
    }

    private void renderPreview(Path pdfPath, Path jpgPath) throws IOException {
        try (PDDocument document = PDDocument.load(pdfPath.toFile())) {
            PDFRenderer renderer = new PDFRenderer(document);
            BufferedImage image = renderer.renderImageWithDPI(0, 150, ImageType.RGB);
            ImageIO.write(image, "jpg", jpgPath.toFile());
        } catch (IOException e) {
            throw new IOException("Error generating certificate preview: " + e.getMessage(), e);
        }
    }

    // Detect tampering by comparing hashes
    public boolean detectTampering(String storedHash, String currentFilePath) {
        String currentHash = calculateFileHash(currentFilePath);
        return currentHash.equals(storedHash);
    }
}