package com.studentcertificate.controller;

import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import com.studentcertificate.service.HashService;
import com.studentcertificate.service.StorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CertificateController {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BlockchainService blockchainService;

    @Autowired
    private HashService hashService;

    @Autowired
    private StorageService storageService;

    // Register student endpoint
    @PostMapping("/register")
    public ResponseEntity<?> registerStudent(@RequestParam("usn") String usn,
                                             @RequestParam("name") String name,
                                             @RequestParam("branch") String branch,
                                             @RequestParam("password") String password,
                                             @RequestParam("file") MultipartFile file) {
        try {
            // Check if USN already exists
            if (studentRepository.existsByUsn(usn)) {
                return ResponseEntity.badRequest()
                        .body("USN already registered: " + usn);
            }

            // Save PDF and calculate hash
            String certificateHash = hashService.pdfToJpg(file, usn);

            // Create student record
            Student student = new Student();
            student.setUsn(usn);
            student.setName(name);
            student.setBranch(branch);
            student.setPassword(password);
            student.setRegisteredFilePath(storageService.getCertificatePdfPath(usn));
            student.setGeneratedHash(certificateHash);
            student.setRegistrationDate(new Date());

            studentRepository.save(student);

            // Add block to blockchain
            blockchainService.addBlock(usn, certificateHash);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Student registered successfully");
            response.put("usn", usn);
            response.put("hash", certificateHash);

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Error: " + e.getMessage());
        }
    }

    // Save hash endpoint
    @PostMapping("/savehash")
    public ResponseEntity<?> saveHash(@RequestParam("usn") String usn,
                                     @RequestParam("hash") String certificateHash) {
        try {
            blockchainService.addBlock(usn, certificateHash);
            return ResponseEntity.ok("Hash saved to blockchain successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Error: " + e.getMessage());
        }
    }

    // Validate hash endpoint
    @PostMapping("/validatehash")
    public ResponseEntity<?> validateHash(@RequestParam("usn") String usn,
                                         @RequestParam("hash") String certificateHash) {
        try {
            Student student = studentRepository.findByUsn(usn);
            if (student == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Student not found: " + usn);
            }

            // For demo: compare with student's hash
            // In production, would compare with actual file hash
            if (student.getGeneratedHash() != null && student.getGeneratedHash().equals(certificateHash)) {
                Map<String, String> response = new HashMap<>();
                response.put("status", "HASHVALIDATED");
                response.put("usn", usn);
                response.put("message", "Hash validated successfully");
                return ResponseEntity.ok(response);
            } else {
                Map<String, String> response = new HashMap<>();
                response.put("status", "TAMPERED");
                response.put("usn", usn);
                response.put("message", "Hash validation failed - certificate may be tampered");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Error: " + e.getMessage());
        }
    }

    // Get student by USN
    @GetMapping("/student/{usn}")
    public ResponseEntity<?> getStudentByUsn(@PathVariable String usn) {
        Student student = studentRepository.findByUsn(usn);
        if (student == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Student not found: " + usn);
        }
        return ResponseEntity.ok(student);
    }

    @GetMapping("/photo/{usn}")
    public ResponseEntity<FileSystemResource> studentPhoto(@PathVariable String usn) throws IOException {
        return serveStoredFile(storageService.resolveReadableFile(usn, false), usn + ".jpg");
    }

    @GetMapping("/preview/{usn}")
    public ResponseEntity<FileSystemResource> certificatePreview(@PathVariable String usn) throws IOException {
        return serveStoredFile(storageService.resolveReadableFile(usn, true), usn + ".jpg");
    }

    // Download certificate file
    @GetMapping("/certificate/{usn}")
    public ResponseEntity<FileSystemResource> downloadCertificate(@PathVariable String usn) throws IOException {
        String filePath = storageService.getCertificatePdfPath(usn);
        File file = new File(filePath);
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }
        FileSystemResource resource = new FileSystemResource(file);
        String contentType = Files.probeContentType(file.toPath());
        if (contentType == null || contentType.isBlank()) {
            contentType = MediaType.APPLICATION_PDF_VALUE;
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + usn + ".pdf\"")
                .body(resource);
    }

    private ResponseEntity<FileSystemResource> serveStoredFile(java.nio.file.Path path, String filename) throws IOException {
        if (path == null || !Files.isRegularFile(path)) {
            return ResponseEntity.notFound().build();
        }
        File file = path.toFile();
        FileSystemResource resource = new FileSystemResource(file);
        String contentType = Files.probeContentType(file.toPath());
        if (contentType == null || contentType.isBlank()) {
            contentType = MediaType.IMAGE_JPEG_VALUE;
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(resource);
    }
}