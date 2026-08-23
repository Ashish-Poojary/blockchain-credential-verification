package com.studentcertificate.config;

import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

@Component
public class AppStartupRunner implements CommandLineRunner {

    @Autowired
    private BlockchainService blockchainService;

    @Autowired
    private StudentRepository studentRepository;

    @Override
    public void run(String... args) throws Exception {
        // Ensure userlogs.json exists on startup
        blockchainService.loadBlockchainFromJson();

        System.out.println("=== Student Certificate Blockchain Application Started ===");
        System.out.println("Blockchain size: " + blockchainService.getBlockchainSize());
        try {
            System.out.println("Database: " + studentRepository.count() + " students registered");
        } catch (Exception e) {
            System.err.println("Database check failed: " + e.getMessage());
        }
        System.out.println("Open http://localhost:8080");
        System.out.println("==============================================");
    }
}