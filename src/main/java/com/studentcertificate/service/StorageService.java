package com.studentcertificate.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Service
public class StorageService {

    @Value("${images.path:${storage.images.path:C:/studentcertificate}}")
    private String imagesPath;

    @Value("${certificates.path:${storage.certificates.path:C:/certificates}}")
    private String certificatesPath;

    public String saveStudentPhoto(MultipartFile file, String usn) throws IOException {
        validateUsn(usn);
        if (file == null || file.isEmpty()) {
            throw new IOException("Student photo is required");
        }
        Path directory = Paths.get(imagesPath);
        Files.createDirectories(directory);
        Path targetPath = directory.resolve(usn + ".jpg");
        copy(file, targetPath);
        return targetPath.toAbsolutePath().toString();
    }

    public String saveStudentPhotoData(byte[] imageBytes, String usn) throws IOException {
        validateUsn(usn);
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IOException("Student photo is required");
        }
        Path directory = Paths.get(imagesPath);
        Files.createDirectories(directory);
        Path targetPath = directory.resolve(usn + ".jpg");
        Files.write(targetPath, imageBytes);
        return targetPath.toAbsolutePath().toString();
    }

    public String getStudentPhotoPath(String usn) {
        validateUsn(usn);
        return Paths.get(imagesPath, usn + ".jpg").toAbsolutePath().toString();
    }

    public String getCertificatePdfPath(String usn) {
        validateUsn(usn);
        return Paths.get(certificatesPath, usn + ".pdf").toAbsolutePath().toString();
    }

    public String getCertificatePreviewPath(String usn) {
        return Paths.get(certificatesPath, usn + ".jpg").toAbsolutePath().toString();
    }

    public Path resolveReadableFile(String usn, boolean certificatePreview) {
        validateUsn(usn);
        Path path = certificatePreview
                ? Paths.get(getCertificatePreviewPath(usn))
                : Paths.get(getStudentPhotoPath(usn));
        if (!Files.isRegularFile(path)) {
            return null;
        }
        return path;
    }

    public static void validateUsn(String usn) {
        if (usn == null || usn.isBlank() || usn.contains("..") || usn.contains("/") || usn.contains("\\")) {
            throw new IllegalArgumentException("Invalid USN");
        }
    }

    public void deleteAllStoredFiles() {
        deleteDirectoryContents(Paths.get(imagesPath));
        deleteDirectoryContents(Paths.get(certificatesPath));
    }

    private void deleteDirectoryContents(Path directory) {
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted((left, right) -> right.getNameCount() - left.getNameCount())
                    .filter(path -> !path.equals(directory))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }

    private void copy(MultipartFile file, Path targetPath) throws IOException {
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}