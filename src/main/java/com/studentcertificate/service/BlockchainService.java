package com.studentcertificate.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.StudentRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Append-only SHA-256 hash-linked ledger persisted to JSON and verifiable against tampering.
 */
@Service
public class BlockchainService {

    @Autowired
    private StudentRepository studentRepository;

    @Value("${blockchain.log.path:userlogs.json}")
    private String blockchainLogPath;

    private final ObjectMapper objectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private final List<Block> blockchain = new ArrayList<>();
    private String previousHash = "0";

    @PostConstruct
    public void init() {
        loadBlockchainFromJson();
    }

    public synchronized void loadBlockchainFromJson() {
        blockchain.clear();
        previousHash = "0";

        Path logPath = Path.of(blockchainLogPath != null ? blockchainLogPath : "userlogs.json");
        if (!Files.exists(logPath) || Files.isDirectory(logPath)) {
            return;
        }

        try {
            if (Files.size(logPath) == 0) {
                return;
            }

            List<Map<String, Object>> rawEntries = objectMapper.readValue(
                    logPath.toFile(),
                    new TypeReference<>() {}
            );
            if (rawEntries == null) {
                return;
            }

            for (Map<String, Object> entry : rawEntries) {
                Object nested = entry.get("block");
                if (!(nested instanceof Map<?, ?> details)) {
                    continue;
                }

                Block block = new Block();
                block.setUsn(asString(details.get("usn")));
                block.setChash(asString(details.get("chash")));
                block.setPreviousHash(asString(details.get("previoushash")));
                block.setHash(asString(details.get("hash")));
                Object ts = details.get("timestamp");
                if (ts instanceof Number number) {
                    block.setTimestamp(number.longValue());
                }
                blockchain.add(block);
            }

            if (!blockchain.isEmpty()) {
                previousHash = safe(blockchain.get(blockchain.size() - 1).getHash());
                if (previousHash.isEmpty()) {
                    previousHash = "0";
                }
            }
        } catch (IOException | ClassCastException e) {
            blockchain.clear();
            previousHash = "0";
        }
    }

    /**
     * Appends a new block to the ledger without modifying or recomputing earlier blocks.
     */
    public synchronized String addBlock(String usn, String certificateHash) {
        if (usn == null || usn.isBlank() || certificateHash == null || certificateHash.isBlank()) {
            throw new IllegalArgumentException("USN and hash are required");
        }
        String normalizedUsn = usn.trim();
        String normalizedHash = certificateHash.trim().toLowerCase();

        Block latestForUsn = findBlockByUsn(normalizedUsn);
        if (latestForUsn != null && normalizedHash.equalsIgnoreCase(safe(latestForUsn.getChash()))) {
            updateStudentHash(normalizedUsn, normalizedHash);
            return latestForUsn.getHash();
        }

        String parentHash = blockchain.isEmpty() ? "0" : blockchain.get(blockchain.size() - 1).getHash();

        Block block = new Block();
        block.setUsn(normalizedUsn);
        block.setChash(normalizedHash);
        block.setPreviousHash(parentHash);
        block.setTimestamp(System.currentTimeMillis());
        block.setHash(calculateHash(block));

        blockchain.add(block);
        previousHash = block.getHash();

        try {
            writelogs();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to persist blockchain log: " + e.getMessage(), e);
        }

        updateStudentHash(normalizedUsn, normalizedHash);
        return block.getHash();
    }

    public synchronized boolean isChainValid() {
        return validateChain().valid();
    }

    public synchronized ChainValidationResult verifyChainFromDisk() {
        loadBlockchainFromJson();
        return validateChain();
    }

    public synchronized ChainValidationResult validateChain() {
        if (blockchain.isEmpty()) {
            return new ChainValidationResult(true, 0, null, null, "Blockchain is empty (0 blocks).");
        }

        for (int i = 0; i < blockchain.size(); i++) {
            Block current = blockchain.get(i);
            String expectedPreviousHash = (i == 0) ? "0" : safe(blockchain.get(i - 1).getHash());

            if (!expectedPreviousHash.equals(safe(current.getPreviousHash()))) {
                return new ChainValidationResult(
                        false,
                        blockchain.size(),
                        i + 1,
                        current.getUsn(),
                        "Block #" + (i + 1) + " previous hash mismatch (chain link broken)."
                );
            }

            String expectedHash = calculateHash(current);
            if (!expectedHash.equals(safe(current.getHash()))) {
                return new ChainValidationResult(
                        false,
                        blockchain.size(),
                        i + 1,
                        current.getUsn(),
                        "Block #" + (i + 1) + " hash mismatch (record data tampered)."
                );
            }
        }

        return new ChainValidationResult(
                true,
                blockchain.size(),
                null,
                null,
                "All " + blockchain.size() + " blocks are cryptographically linked and intact."
        );
    }

    private void updateStudentHash(String usn, String certificateHash) {
        if (studentRepository == null) {
            return;
        }
        Student student = studentRepository.findByUsn(usn);
        if (student != null) {
            student.setGeneratedHash(certificateHash);
            studentRepository.save(student);
        }
    }

    String calculateHash(Block block) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String payload = safe(block.getPreviousHash())
                    + "|" + safe(block.getUsn())
                    + "|" + safe(block.getChash())
                    + "|" + block.getTimestamp();
            byte[] bytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte value : bytes) {
                sb.append(String.format("%02x", value));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public synchronized void writelogs() throws IOException {
        List<Map<String, Object>> blockList = new ArrayList<>(blockchain.size());
        for (Block block : blockchain) {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("usn", block.getUsn());
            details.put("chash", block.getChash());
            details.put("previoushash", block.getPreviousHash());
            details.put("hash", block.getHash());
            details.put("timestamp", block.getTimestamp());

            Map<String, Object> wrapper = new LinkedHashMap<>();
            wrapper.put("block", details);
            blockList.add(wrapper);
        }

        Path logPath = Path.of(blockchainLogPath != null ? blockchainLogPath : "userlogs.json");
        if (logPath.getParent() != null) {
            Files.createDirectories(logPath.getParent());
        }
        objectMapper.writeValue(logPath.toFile(), blockList);
    }

    public synchronized int getBlockchainSize() {
        return blockchain.size();
    }

    public synchronized void reset() {
        blockchain.clear();
        previousHash = "0";
        try {
            writelogs();
        } catch (IOException e) {
            System.err.println("Error resetting blockchain logs: " + e.getMessage());
        }
    }

    public synchronized List<Block> getBlocks() {
        return new ArrayList<>(blockchain);
    }

    public synchronized Block findBlockByUsn(String usn) {
        if (usn == null) {
            return null;
        }
        String normalizedUsn = usn.trim();
        for (int i = blockchain.size() - 1; i >= 0; i--) {
            Block block = blockchain.get(i);
            if (normalizedUsn.equalsIgnoreCase(safe(block.getUsn()))) {
                return block;
            }
        }
        return null;
    }

    public static String formatTimestamp(long timestamp) {
        if (timestamp <= 0) {
            return "Timestamp not available";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(timestamp));
    }

    public synchronized Block getLastBlock() {
        if (blockchain.isEmpty()) {
            return null;
        }
        return blockchain.get(blockchain.size() - 1);
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static String asString(Object value) {
        return value == null ? null : value.toString();
    }

    public record ChainValidationResult(
            boolean valid,
            int blockCount,
            Integer invalidBlockIndex,
            String invalidUsn,
            String message
    ) {
    }

    public static class Block {
        private String hash;
        private String previousHash;
        private String usn;
        private String chash;
        private long timestamp;

        public String getHash() { return hash; }
        public void setHash(String hash) { this.hash = hash; }

        public String getPreviousHash() { return previousHash; }
        public void setPreviousHash(String previousHash) { this.previousHash = previousHash; }

        public String getUsn() { return usn; }
        public void setUsn(String usn) { this.usn = usn; }

        public String getChash() { return chash; }
        public void setChash(String chash) { this.chash = chash; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }
}
