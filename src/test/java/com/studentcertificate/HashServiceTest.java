package com.studentcertificate;

import com.studentcertificate.service.HashService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class HashServiceTest {

    private final HashService hashService = new HashService();

    @Test
    void calculatesDeterministicSha256Hash() {
        byte[] content = "Academic Certificate Payload".getBytes(StandardCharsets.UTF_8);

        String hash1 = hashService.calculateHash(content);
        String hash2 = hashService.calculateHash(content);

        assertThat(hash1)
                .hasSize(64)
                .matches("^[0-9a-f]{64}$")
                .isEqualTo(hash2);
    }

    @Test
    void detectsFileTamperingWhenEvenOneByteChanges(@TempDir Path tempDir) throws Exception {
        Path certFile = tempDir.resolve("1BI21CS001.pdf");
        Files.writeString(certFile, "Official Certificate Content", StandardCharsets.UTF_8);

        String originalHash = hashService.calculateFileHash(certFile.toString());
        assertThat(hashService.detectTampering(originalHash, certFile.toString())).isTrue();

        // Simulate tampering with the certificate file on disk
        Files.writeString(certFile, "Official Certificate Content!", StandardCharsets.UTF_8);
        assertThat(hashService.detectTampering(originalHash, certFile.toString())).isFalse();
    }
}
