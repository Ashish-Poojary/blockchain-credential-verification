package com.studentcertificate.controller;

import com.studentcertificate.dto.StudentDto;
import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import com.studentcertificate.service.HashService;
import com.studentcertificate.service.StorageService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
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

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    public ResponseEntity<?> registerStudent(@RequestParam("usn") String usn,
                                             @RequestParam("name") String name,
                                             @RequestParam("branch") String branch,
                                             @RequestParam("password") String password,
                                             @RequestParam("file") MultipartFile file) {
        try {
            if (studentRepository.existsByUsn(usn)) {
                return ResponseEntity.badRequest()
                        .body("USN already registered: " + usn);
            }

            String certificateHash = hashService.pdfToJpg(file, usn);

            Student student = new Student();
            student.setUsn(usn);
            student.setName(name);
            student.setBranch(branch);
            student.setPassword(passwordEncoder.encode(password));
            student.setRegisteredFilePath(storageService.getCertificatePdfPath(usn));
            student.setGeneratedHash(certificateHash);
            student.setRegistrationDate(new Date());

            studentRepository.save(student);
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

    @PostMapping("/validatehash")
    public ResponseEntity<?> validateHash(@RequestParam("usn") String usn,
                                         @RequestParam("hash") String certificateHash) {
        try {
            Student student = studentRepository.findByUsn(usn);
            if (student == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Student not found: " + usn);
            }

            if (student.getGeneratedHash() != null && student.getGeneratedHash().equalsIgnoreCase(certificateHash.trim())) {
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

    @GetMapping("/student/{usn}")
    public ResponseEntity<?> getStudentByUsn(@PathVariable String usn, Authentication authentication) {
        if (!canAccessStudentRecord(authentication, usn)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
        }
        Student student = studentRepository.findByUsn(usn);
        if (student == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Student not found: " + usn);
        }
        return ResponseEntity.ok(StudentDto.from(student));
    }

    @GetMapping("/blockchain/verify")
    public ResponseEntity<BlockchainService.ChainValidationResult> verifyBlockchain() {
        return ResponseEntity.ok(blockchainService.verifyChainFromDisk());
    }

    @GetMapping("/photo/{usn}")
    public ResponseEntity<FileSystemResource> studentPhoto(@PathVariable String usn, Authentication authentication) throws IOException {
        if (!canAccessStudentRecord(authentication, usn)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return serveStoredFile(storageService.resolveReadableFile(usn, false), usn + ".jpg");
    }

    @GetMapping("/preview/{usn}")
    public ResponseEntity<FileSystemResource> certificatePreview(
            @PathVariable String usn,
            Authentication authentication,
            HttpSession session) throws IOException {
        HttpStatus denied = checkCertificateAccess(authentication, session, usn);
        if (denied != null) {
            return ResponseEntity.status(denied).build();
        }
        return serveStoredFile(storageService.resolveReadableFile(usn, true), usn + ".jpg");
    }

    @GetMapping("/certificate/{usn}")
    public ResponseEntity<FileSystemResource> downloadCertificate(
            @PathVariable String usn,
            Authentication authentication,
            HttpSession session) throws IOException {
        HttpStatus denied = checkCertificateAccess(authentication, session, usn);
        if (denied != null) {
            return ResponseEntity.status(denied).build();
        }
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

    private boolean canAccessStudentRecord(Authentication authentication, String targetUsn) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (hasRole(authentication, "ROLE_ADMIN")) {
            return true;
        }
        return hasRole(authentication, "ROLE_STUDENT")
                && targetUsn != null
                && targetUsn.trim().equalsIgnoreCase(authentication.getName());
    }

    private HttpStatus checkCertificateAccess(Authentication authentication, HttpSession session, String targetUsn) {
        if (isAuthenticated(authentication)) {
            if (hasRole(authentication, "ROLE_ADMIN")) {
                return null;
            }
            if (hasRole(authentication, "ROLE_STUDENT")
                    && targetUsn != null
                    && targetUsn.trim().equalsIgnoreCase(authentication.getName())) {
                return null;
            }
            return HttpStatus.FORBIDDEN;
        }

        if (session != null) {
            Object verifiedGuestUsn = session.getAttribute("verifiedGuestUsn");
            if (verifiedGuestUsn != null && verifiedGuestUsn.toString().equalsIgnoreCase(targetUsn.trim())) {
                return null;
            }
        }
        return HttpStatus.UNAUTHORIZED;
    }

    private static boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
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
