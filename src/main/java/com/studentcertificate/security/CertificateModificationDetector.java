package com.studentcertificate.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Date;

public final class CertificateModificationDetector {

    private CertificateModificationDetector() {
    }

    public static ModificationAnalysisResult analyze(String usn, String filePath, String originalHash, String currentHash) throws IOException {
        Path path = Path.of(filePath);
        ModificationAnalysisResult result = new ModificationAnalysisResult();
        result.setUsn(usn);
        result.setDetectionTime(new Date());
        result.setOriginalHash(originalHash);
        result.setCurrentHash(currentHash);
        result.setModified(originalHash == null || currentHash == null
                || !originalHash.trim().equalsIgnoreCase(currentHash.trim()));
        result.setStatus(result.isModified() ? "TAMPERED" : "HASHVALIDATED");
        result.setMessage(result.isModified() ? "Certificate hash does not match the stored value." : "Certificate validated successfully.");
        result.setModificationType(result.isModified() ? "HASH_MISMATCH" : "NOT_MODIFIED");
        result.setFileType(detectFileType(path));

        if (Files.exists(path)) {
            BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class);
            result.setFileSize(attributes.size());
            result.setFileLastModified(new Date(attributes.lastModifiedTime().toMillis()));
            result.setFileCreationTime(new Date(attributes.creationTime().toMillis()));
            result.setFileLastAccessTime(new Date(attributes.lastAccessTime().toMillis()));
        }

        result.setSimilarityPercentage(calculateSimilarityPercentage(originalHash, currentHash));
        result.setContentAnalysis(result.isModified() ? "Stored hash and uploaded hash differ." : "Stored hash and uploaded hash match.");
        result.setContentEntropy(result.isModified() ? 1.0d : 0.0d);
        result.setTamperingDetails(result.isModified() ? "The uploaded certificate hash differs from the blockchain record." : "No tampering detected.");
        return result;
    }

    private static String detectFileType(Path path) {
        String fileName = path.getFileName().toString();
        int index = fileName.lastIndexOf('.');
        return index >= 0 ? fileName.substring(index + 1).toUpperCase() : "UNKNOWN";
    }

    private static double calculateSimilarityPercentage(String left, String right) {
        if (left == null || right == null || left.isEmpty() || right.isEmpty()) {
            return 0.0d;
        }

        int length = Math.min(left.length(), right.length());
        int matches = 0;
        for (int index = 0; index < length; index++) {
            if (left.charAt(index) == right.charAt(index)) {
                matches++;
            }
        }

        return Math.round(((matches * 100.0d) / length) * 100.0d) / 100.0d;
    }

    public static final class ModificationAnalysisResult {
        private String usn;
        private Date detectionTime;
        private String modificationType;
        private String fileType;
        private String originalHash;
        private String currentHash;
        private double similarityPercentage;
        private long fileSize;
        private Date fileLastModified;
        private Date fileCreationTime;
        private Date fileLastAccessTime;
        private String contentAnalysis;
        private double contentEntropy;
        private String status;
        private String message;
        private String tamperingDetails;
        private boolean modified;

        public String getUsn() { return usn; }
        public void setUsn(String usn) { this.usn = usn; }

        public Date getDetectionTime() { return detectionTime; }
        public void setDetectionTime(Date detectionTime) { this.detectionTime = detectionTime; }

        public String getModificationType() { return modificationType; }
        public void setModificationType(String modificationType) { this.modificationType = modificationType; }

        public String getFileType() { return fileType; }
        public void setFileType(String fileType) { this.fileType = fileType; }

        public String getOriginalHash() { return originalHash; }
        public void setOriginalHash(String originalHash) { this.originalHash = originalHash; }

        public String getCurrentHash() { return currentHash; }
        public void setCurrentHash(String currentHash) { this.currentHash = currentHash; }

        public double getSimilarityPercentage() { return similarityPercentage; }
        public void setSimilarityPercentage(double similarityPercentage) { this.similarityPercentage = similarityPercentage; }

        public long getFileSize() { return fileSize; }
        public void setFileSize(long fileSize) { this.fileSize = fileSize; }

        public Date getFileLastModified() { return fileLastModified; }
        public void setFileLastModified(Date fileLastModified) { this.fileLastModified = fileLastModified; }

        public Date getFileCreationTime() { return fileCreationTime; }
        public void setFileCreationTime(Date fileCreationTime) { this.fileCreationTime = fileCreationTime; }

        public Date getFileLastAccessTime() { return fileLastAccessTime; }
        public void setFileLastAccessTime(Date fileLastAccessTime) { this.fileLastAccessTime = fileLastAccessTime; }

        public String getContentAnalysis() { return contentAnalysis; }
        public void setContentAnalysis(String contentAnalysis) { this.contentAnalysis = contentAnalysis; }

        public double getContentEntropy() { return contentEntropy; }
        public void setContentEntropy(double contentEntropy) { this.contentEntropy = contentEntropy; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public String getTamperingDetails() { return tamperingDetails; }
        public void setTamperingDetails(String tamperingDetails) { this.tamperingDetails = tamperingDetails; }

        public boolean isModified() { return modified; }
        public void setModified(boolean modified) { this.modified = modified; }
    }
}
