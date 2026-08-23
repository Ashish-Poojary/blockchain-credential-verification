package com.studentcertificate.controller;

import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import com.studentcertificate.service.HashService;
import com.studentcertificate.service.MailService;
import com.studentcertificate.service.StorageService;
import security.CertificateModificationDetector;
import security.CertificateModificationDetector.ModificationAnalysisResult;
import utils.ConfigReader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Date;

@Controller
public class LegacyJspController {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BlockchainService blockchainService;

    @Autowired
    private HashService hashService;

    @Autowired
    private StorageService storageService;

    @Autowired
    private MailService mailService;

    @GetMapping("/resetdata")
    public String resetData() {
        blockchainService.reset();
        studentRepository.deleteAll();
        storageService.deleteAllStoredFiles();
        return "redirect:viewhash.jsp?msg=RESET";
    }

    @PostMapping("/registerstudent")
    public String registerStudent(@RequestParam("usn") String usn,
                                  @RequestParam("t1") String name,
                                  @RequestParam("t2") String mobile,
                                  @RequestParam("t4") String email,
                                  @RequestParam(value = "t3", required = false) MultipartFile photo,
                                  @RequestParam(value = "croppedPhoto", required = false) String croppedPhoto,
                                  HttpSession session) {
        try {
            String trimmedUsn = usn == null ? "" : usn.trim();
            String trimmedName = name == null ? "" : name.trim();
            String trimmedMobile = mobile == null ? "" : mobile.trim();
            String trimmedEmail = email == null ? "" : email.trim();

            session.setAttribute("formUsn", trimmedUsn);
            session.setAttribute("formName", trimmedName);
            session.setAttribute("formMobile", trimmedMobile);
            session.setAttribute("formEmail", trimmedEmail);

            if (trimmedUsn.isBlank() || studentRepository.existsByUsn(trimmedUsn)) {
                session.setAttribute("formUsn", "");
                return "redirect:registerstudent.jsp?msg=EXIST_USN";
            }
            if (!trimmedMobile.isBlank() && studentRepository.existsByMobile(trimmedMobile)) {
                session.setAttribute("formMobile", "");
                return "redirect:registerstudent.jsp?msg=EXIST_MOBILE";
            }
            if (!trimmedEmail.isBlank() && studentRepository.existsByEmailIdIgnoreCase(trimmedEmail)) {
                session.setAttribute("formEmail", "");
                return "redirect:registerstudent.jsp?msg=EXIST_EMAIL";
            }

            String photoPath;
            if (croppedPhoto != null && croppedPhoto.startsWith("data:image")) {
                photoPath = storageService.saveStudentPhotoData(decodeDataUrl(croppedPhoto), trimmedUsn);
            } else {
                photoPath = storageService.saveStudentPhoto(photo, trimmedUsn);
            }
            String loginPassword = generateRandomPassword();

            Student student = new Student();
            student.setUsn(trimmedUsn);
            student.setName(trimmedName);
            student.setMobile(trimmedMobile);
            student.setEmailId(trimmedEmail);
            student.setPassword(loginPassword);
            student.setRegisteredFilePath(photoPath);
            student.setRegistrationDate(new Date());
            studentRepository.save(student);

            session.setAttribute("usn", trimmedUsn);
            session.setAttribute("fpath", photoPath);
            session.removeAttribute("formUsn");
            session.removeAttribute("formName");
            session.removeAttribute("formMobile");
            session.removeAttribute("formEmail");

            try {
                mailService.sendStudentCredentials(trimmedEmail, trimmedName, trimmedUsn, loginPassword);
            } catch (Exception e) {
                System.err.println("Failed to send student credentials email: " + e.getMessage());
                return "redirect:registerstudent.jsp?msg=MAILFAIL";
            }

            return "redirect:registerstudent.jsp?msg=SUCCESS";
        } catch (IOException | IllegalArgumentException e) {
            return "redirect:registerstudent.jsp?msg=ERROR";
        }
    }

    @PostMapping("/uploadcertificate")
    public String uploadCertificate(@RequestParam("usn") String usn,
                                    @RequestParam("t3") MultipartFile certificate,
                                    HttpSession session) {
        try {
            String studentUsn = usn == null ? "" : usn.trim();
            Student student = studentRepository.findByUsn(studentUsn);
            if (student == null) {
                return "redirect:uploadcertificate.jsp?msg=NOTFOUND";
            }

            String certificateHash = hashService.pdfToJpg(certificate, studentUsn);
            student.setGeneratedHash(certificateHash);
            studentRepository.save(student);

            session.setAttribute("usn", studentUsn);
            session.setAttribute("hash", certificateHash);
            session.setAttribute("fpath", storageService.getCertificatePreviewPath(studentUsn));

            return "redirect:uploadsuccess.jsp?msg=SUCCESS";
        } catch (IOException e) {
            return "redirect:uploadcertificate.jsp?msg=ERROR";
        }
    }

    @PostMapping("/savehash")
    public String saveHash(@RequestParam(value = "usn", required = false) String usn,
                           @RequestParam(value = "hash", required = false) String hash,
                           HttpSession session) {
        String resolvedUsn = usn != null && !usn.isBlank() ? usn.trim() : (String) session.getAttribute("usn");
        String resolvedHash = hash != null && !hash.isBlank() ? hash.trim() : (String) session.getAttribute("hash");

        if (resolvedUsn == null || resolvedHash == null) {
            return "redirect:uploadsuccess.jsp?msg=ERROR";
        }

        try {
            blockchainService.addBlock(resolvedUsn, resolvedHash);
            session.setAttribute("usn", resolvedUsn);
            session.setAttribute("hash", resolvedHash);
            return "redirect:viewhash.jsp?msg=HASHSAVESUCCESS";
        } catch (Exception e) {
            System.err.println("Failed to save hash: " + e.getMessage());
            return "redirect:uploadsuccess.jsp?msg=ERROR";
        }
    }

    @PostMapping("/enhancedvalidatehash")
    public String enhancedValidateHash(@RequestParam("usn") String usn,
                                       @RequestParam("hash") String hash,
                                       HttpSession session) throws IOException {
        return validateHash(usn, hash, session, false);
    }

    @PostMapping("/guestvalidatehash")
    public String guestValidateHash(@RequestParam("usn") String usn,
                                    @RequestParam("hash") String hash,
                                    HttpSession session) throws IOException {
        return validateHash(usn, hash, session, true);
    }

    @PostMapping("/sendIssueMail")
    public String sendIssueMail(@RequestParam("email") String email,
                                @RequestParam("usn") String usn,
                                @RequestParam("subject") String subject,
                                @RequestParam("message") String message) {
        try {
            mailService.sendIssueReport(email, ConfigReader.getAdminEmail(), subject, message, usn);
            return "redirect:downloadcertificate.jsp?msg=ISSUESENT";
        } catch (Exception e) {
            System.err.println("Failed to send issue email: " + e.getMessage());
            return "redirect:downloadcertificate.jsp?msg=MAILFAIL";
        }
    }

    private String validateHash(String usn, String hash, HttpSession session, boolean guestView) throws IOException {
        String studentUsn = usn == null ? "" : usn.trim();
        String submittedHash = hash == null ? "" : hash.trim();
        session.setAttribute("usn", studentUsn);
        session.setAttribute("submittedHash", submittedHash);

        Student student = studentRepository.findByUsn(studentUsn);
        if (student == null) {
            session.removeAttribute("modificationAnalysis");
            return guestView
                    ? "redirect:guestresults.jsp?status=notfound&usn=" + studentUsn
                    : "redirect:downloadcertificate.jsp?msg=NOTFOUND";
        }

        String storedHash = student.getGeneratedHash();
        session.setAttribute("storedHash", storedHash);
        if (storedHash != null && storedHash.trim().equalsIgnoreCase(submittedHash)) {
            session.removeAttribute("modificationAnalysis");
            return guestView
                    ? "redirect:guestresults.jsp?status=authentic&usn=" + studentUsn
                    : "redirect:downloadcertificate.jsp?msg=HASHVALIDATED";
        }

        ModificationAnalysisResult analysis = CertificateModificationDetector.analyze(
                studentUsn,
                storageService.getCertificatePdfPath(studentUsn),
                storedHash,
                submittedHash
        );
        analysis.setModified(true);
        session.setAttribute("modificationAnalysis", analysis);

        return guestView
                ? "redirect:guestresults.jsp?status=tampered&usn=" + studentUsn
                : "redirect:modificationdetails.jsp";
    }

    private String generateRandomPassword() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            password.append(chars.charAt(random.nextInt(chars.length())));
        }
        return password.toString();
    }

    private byte[] decodeDataUrl(String dataUrl) {
        int comma = dataUrl.indexOf(',');
        if (comma < 0) {
            throw new IllegalArgumentException("Invalid cropped photo");
        }
        return java.util.Base64.getDecoder().decode(dataUrl.substring(comma + 1));
    }
}