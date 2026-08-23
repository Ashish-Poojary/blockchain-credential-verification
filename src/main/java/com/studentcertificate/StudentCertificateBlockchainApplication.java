package com.studentcertificate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;

@SpringBootApplication
@EntityScan("com.studentcertificate.entity")
public class StudentCertificateBlockchainApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudentCertificateBlockchainApplication.class, args);
    }
}
