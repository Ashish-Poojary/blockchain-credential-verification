package com.studentcertificate;

import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class BlockchainServiceTest {

    @TempDir
    Path tempDir;

    private Path logFile;
    private BlockchainService blockchainService;

    @BeforeEach
    void setUp() {
        logFile = tempDir.resolve("userlogs.json");
        blockchainService = new BlockchainService();
        ReflectionTestUtils.setField(blockchainService, "studentRepository", mock(StudentRepository.class));
        ReflectionTestUtils.setField(blockchainService, "blockchainLogPath", logFile.toString());
        blockchainService.loadBlockchainFromJson();
    }

    @Test
    void appendsBlocksWithoutRecomputingOrRemovingPreviousBlocks() {
        String hash1 = blockchainService.addBlock("1BI21CS001", "a".repeat(64));
        String hash2 = blockchainService.addBlock("1BI21CS002", "b".repeat(64));
        // Updating the first student's certificate appends Block #3 rather than mutating Block #1
        String hash3 = blockchainService.addBlock("1BI21CS001", "c".repeat(64));

        List<BlockchainService.Block> blocks = blockchainService.getBlocks();
        assertThat(blocks).hasSize(3);
        assertThat(blocks.get(0).getPreviousHash()).isEqualTo("0");
        assertThat(blocks.get(0).getHash()).isEqualTo(hash1);

        assertThat(blocks.get(1).getPreviousHash()).isEqualTo(hash1);
        assertThat(blocks.get(1).getHash()).isEqualTo(hash2);

        assertThat(blocks.get(2).getPreviousHash()).isEqualTo(hash2);
        assertThat(blocks.get(2).getHash()).isEqualTo(hash3);

        assertThat(blockchainService.isChainValid()).isTrue();
    }

    @Test
    void detectsTamperingInJsonLedgerInsteadOfSilentlyHealing() throws Exception {
        String certHash = "d".repeat(64);
        blockchainService.addBlock("1BI21CS010", certHash);
        blockchainService.addBlock("1BI21CS011", "e".repeat(64));

        assertThat(blockchainService.verifyChainFromDisk().valid()).isTrue();

        // Tamper directly with the stored certificate hash inside userlogs.json
        String json = Files.readString(logFile, StandardCharsets.UTF_8);
        String tampered = json.replace(certHash, "f".repeat(64));
        assertThat(tampered).isNotEqualTo(json);
        Files.writeString(logFile, tampered, StandardCharsets.UTF_8);

        BlockchainService.ChainValidationResult result = blockchainService.verifyChainFromDisk();
        assertThat(result.valid()).isFalse();
        assertThat(result.invalidBlockIndex()).isEqualTo(1);
        assertThat(result.invalidUsn()).isEqualTo("1BI21CS010");
        assertThat(blockchainService.isChainValid()).isFalse();
    }

    @Test
    void doesNotAppendDuplicateBlockForSameUsnAndHash() {
        String first = blockchainService.addBlock("1BI21CS020", "1".repeat(64));
        String second = blockchainService.addBlock("1BI21CS020", "1".repeat(64));

        assertThat(second).isEqualTo(first);
        assertThat(blockchainService.getBlockchainSize()).isEqualTo(1);
    }
}
