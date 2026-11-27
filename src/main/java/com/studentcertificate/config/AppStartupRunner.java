package com.studentcertificate.config;

import com.studentcertificate.entity.Admin;
import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.AdminRepository;
import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AppStartupRunner implements CommandLineRunner {

    @Autowired
    private BlockchainService blockchainService;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        blockchainService.loadBlockchainFromJson();
        upgradeLegacyPlaintextPasswords();

        System.out.println("=== Student Certificate Blockchain Application Started ===");
        System.out.println("Blockchain size: " + blockchainService.getBlockchainSize());
        System.out.println("Chain valid: " + blockchainService.isChainValid());
        try {
            System.out.println("Database: " + studentRepository.count() + " students registered");
        } catch (Exception e) {
            System.err.println("Database check failed: " + e.getMessage());
        }
        System.out.println("Open http://localhost:8080");
        System.out.println("==============================================");
    }

    private void upgradeLegacyPlaintextPasswords() {
        try {
            List<Admin> admins = adminRepository.findAll();
            for (Admin admin : admins) {
                String pwd = admin.getPassword();
                if (pwd != null && !pwd.isBlank() && !isBCryptHash(pwd)) {
                    admin.setPassword(passwordEncoder.encode(pwd));
                    adminRepository.save(admin);
                }
            }
        } catch (Exception e) {
            System.err.println("Admin password check skipped: " + e.getMessage());
        }

        try {
            List<Student> students = studentRepository.findAll();
            for (Student student : students) {
                String pwd = student.getPassword();
                if (pwd != null && !pwd.isBlank() && !isBCryptHash(pwd)) {
                    student.setPassword(passwordEncoder.encode(pwd));
                    studentRepository.save(student);
                }
            }
        } catch (Exception e) {
            System.err.println("Student password check skipped: " + e.getMessage());
        }
    }

    private static boolean isBCryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }
}
