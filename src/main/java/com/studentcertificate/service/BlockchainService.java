package com.studentcertificate.service;

import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.StudentRepository;
import jakarta.annotation.PostConstruct;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BlockchainService {

    @Autowired
    private StudentRepository studentRepository;

    @Value("${blockchain.log.path:userlogs.json}")
    private String blockchainLogPath;

    private final List<Block> blockchain = new ArrayList<>();
    private String previousHash = "0";
    private static volatile BlockchainService instance;

    @PostConstruct
    public void init() {
        instance = this;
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

            JSONParser parser = new JSONParser();
            Object obj;
            try (FileReader reader = new FileReader(logPath.toFile())) {
                obj = parser.parse(reader);
            }

            if (!(obj instanceof JSONArray blockList)) {
                return;
            }

            for (Object blockObj : blockList) {
                if (!(blockObj instanceof JSONObject blockDetails)) {
                    continue;
                }
                Object nested = blockDetails.get("block");
                if (!(nested instanceof JSONObject details)) {
                    continue;
                }

                Block b = new Block();
                b.setUsn((String) details.get("usn"));
                b.setChash((String) details.get("chash"));
                b.setPreviousHash((String) details.get("previoushash"));
                b.setHash((String) details.get("hash"));
                if (details.get("timestamp") instanceof Number timestamp) {
                    b.setTimestamp(timestamp.longValue());
                }
                blockchain.add(b);
            }

            compactToLatestPerUsn();
            try {
                writelogs();
            } catch (IOException e) {
                System.err.println("Error compacting blockchain logs: " + e.getMessage());
            }
        } catch (IOException | ParseException | ClassCastException e) {
            blockchain.clear();
            previousHash = "0";
        }
    }

    public synchronized String addBlock(String usn, String certificateHash) {
        if (usn == null || usn.isBlank() || certificateHash == null || certificateHash.isBlank()) {
            throw new IllegalArgumentException("USN and hash are required");
        }
        String normalizedUsn = usn.trim();
        String normalizedHash = certificateHash.trim().toLowerCase();

        Block existing = findBlockByUsn(normalizedUsn);
        if (existing != null && normalizedHash.equalsIgnoreCase(safe(existing.getChash()))) {
            updateStudentHash(normalizedUsn, normalizedHash);
            return existing.getHash();
        }

        blockchain.removeIf(block -> normalizedUsn.equalsIgnoreCase(safe(block.getUsn())));

        Block b = new Block();
        b.setUsn(normalizedUsn);
        b.setChash(normalizedHash);
        b.setPreviousHash(previousHash);
        b.setTimestamp(System.currentTimeMillis());
        b.setHash(calculateHash(b));
        blockchain.add(b);
        previousHash = b.getHash();

        try {
            compactToLatestPerUsn();
            writelogs();
        } catch (IOException e) {
            System.err.println("Error writing blockchain logs: " + e.getMessage());
        }

        updateStudentHash(normalizedUsn, normalizedHash);
        return b.getHash();
    }

    private void updateStudentHash(String usn, String certificateHash) {
        Student student = studentRepository.findByUsn(usn);
        if (student != null) {
            student.setGeneratedHash(certificateHash);
            studentRepository.save(student);
        }
    }

    private void compactToLatestPerUsn() {
        Map<String, Block> unique = new LinkedHashMap<>();
        for (Block block : blockchain) {
            String key = safe(block.getUsn()).toLowerCase();
            if (key.isBlank()) {
                continue;
            }
            Block previous = unique.get(key);
            if (previous == null || block.getTimestamp() >= previous.getTimestamp()) {
                unique.put(key, block);
            }
        }

        blockchain.clear();
        previousHash = "0";
        for (Block block : unique.values()) {
            block.setPreviousHash(previousHash);
            if (block.getTimestamp() <= 0) {
                block.setTimestamp(System.currentTimeMillis());
            }
            block.setHash(calculateHash(block));
            blockchain.add(block);
            previousHash = block.getHash();
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String calculateHash(Block b) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(
                    (b.getPreviousHash() + b.getUsn() + b.getChash() + Long.toString(b.getTimestamp())).getBytes()
            );
            StringBuilder sb = new StringBuilder();
            for (byte bVal : bytes) {
                sb.append(String.format("%02x", bVal));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error calculating hash: " + e.getMessage());
        }
    }

    public void writelogs() throws IOException {
        JSONArray blockList = new JSONArray();
        for (Block b : blockchain) {
            JSONObject blockDetails = new JSONObject();
            blockDetails.put("usn", b.getUsn());
            blockDetails.put("chash", b.getChash());
            blockDetails.put("previoushash", b.getPreviousHash());
            blockDetails.put("hash", b.getHash());
            if (b.getTimestamp() != 0) {
                blockDetails.put("timestamp", b.getTimestamp());
            }
            JSONObject blockObject = new JSONObject();
            blockObject.put("block", blockDetails);
            blockList.add(blockObject);
        }

        try (FileWriter file = new FileWriter(blockchainLogPath)) {
            file.write(blockList.toJSONString());
            file.flush();
        }
    }

    public int getBlockchainSize() {
        return blockchain.size();
    }

    public static BlockchainService getInstance() {
        return instance;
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
            return "Timestamp not available (pre-timestamp feature)";
        }
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(timestamp));
    }

    public Block getLastBlock() {
        if (blockchain.isEmpty()) {
            return null;
        }
        return blockchain.get(blockchain.size() - 1);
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
