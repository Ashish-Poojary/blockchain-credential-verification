package com.studentcertificate.service;

import jakarta.annotation.PostConstruct;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    private final JavaMailSender mailSender;

    @Value("${email.from.address:${email.smtp.username:${spring.mail.username:}}}")
    private String fromAddress;

    public MailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @PostConstruct
    public void normalizeSmtpPassword() {
        if (mailSender instanceof JavaMailSenderImpl impl) {
            String password = impl.getPassword();
            if (password != null) {
                impl.setPassword(password.replace(" ", ""));
            }
        }
    }

    public void sendStudentCredentials(String studentEmail, String studentName, String usn, String password) {
        String displayName = studentName == null || studentName.isBlank() ? "Student" : studentName;
        String body = "Dear " + displayName + ",\n\n"
                + "Your student account has been created for the Academic Credential Verification System.\n\n"
                + "USN: " + usn + "\n"
                + "Password: " + password + "\n\n"
                + "Please use these details to log in on the student portal.\n\n"
                + "Regards,\nAcademic Credential Verification System";
        send(studentEmail, "Student Login Credentials - " + usn, body);
    }

    public void sendIssueReport(String studentEmail, String adminEmail, String subject, String message, String usn) {
        String body = "Issue reported for USN: " + usn + "\n"
                + "Student email: " + studentEmail + "\n\n"
                + message;
        String destination = adminEmail == null || adminEmail.isBlank() ? fromAddress : adminEmail;
        send(destination, subject, body);
    }

    public void sendVerifierMismatchEmail(String studentEmail, String studentUsn, String verifierMessage) {
        String body = "Hello,\n\n"
                + "A verifier reported a certificate mismatch for USN: " + studentUsn + "\n\n"
                + "Message:\n" + verifierMessage + "\n\n"
                + "Please log in to the student portal to check your certificate.";
        send(studentEmail, "Certificate Mismatch Notification - " + studentUsn, body);
    }

    private void send(String toAddress, String subject, String body) {
        if (toAddress == null || toAddress.isBlank()) {
            throw new IllegalStateException("Email destination is empty");
        }
        if (fromAddress == null || fromAddress.isBlank()) {
            throw new IllegalStateException("SMTP from address is not configured");
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, false, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toAddress);
            helper.setSubject(subject);
            helper.setText(body);
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to send email: " + e.getMessage(), e);
        }
    }
}
