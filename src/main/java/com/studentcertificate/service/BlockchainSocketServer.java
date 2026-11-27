package com.studentcertificate.service;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
import java.util.Vector;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
@ConditionalOnProperty(name = "blockchain.socket.enabled", havingValue = "true", matchIfMissing = true)
public class BlockchainSocketServer {

    private final BlockchainService blockchainService;
    private final int port;
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "blockchain-socket");
        thread.setDaemon(true);
        return thread;
    });

    private volatile ServerSocket serverSocket;

    public BlockchainSocketServer(
            BlockchainService blockchainService,
            @Value("${blockchain.socket.port:3000}") int port
    ) {
        this.blockchainService = blockchainService;
        this.port = port;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        executor.submit(this::listen);
    }

    private void listen() {
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("Blockchain socket server listening on port " + port);
            while (!serverSocket.isClosed()) {
                Socket client = serverSocket.accept();
                executor.submit(() -> handleClient(client));
            }
        } catch (SocketException closed) {
            // shutdown
        } catch (Exception e) {
            System.err.println("Blockchain socket server failed: " + e.getMessage());
        }
    }

    private void handleClient(Socket client) {
        try (client;
             ObjectOutputStream out = new ObjectOutputStream(client.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(client.getInputStream())) {
            client.setSoTimeout(10000);
            Object command = in.readObject();
            if (!(command instanceof String request)) {
                return;
            }

            switch (request) {
                case "GETALLHASH" -> sendAllHashes(out);
                case "GETMYHASH" -> sendMyHash(in, out);
                case "GETTIMESTAMP" -> sendTimestamp(in, out);
                default -> {
                    out.writeObject("UNKNOWN");
                    out.flush();
                }
            }
        } catch (Exception e) {
            System.err.println("Blockchain socket client error: " + e.getMessage());
        }
    }

    private void sendAllHashes(ObjectOutputStream out) throws Exception {
        List<BlockchainService.Block> blocks = blockchainService.getBlocks();
        if (blocks.isEmpty()) {
            out.writeObject("FAIL");
            out.flush();
            return;
        }

        Vector<String> rows = new Vector<>();
        for (BlockchainService.Block block : blocks) {
            rows.add(block.getUsn() + "$" + block.getChash() + "$" + BlockchainService.formatTimestamp(block.getTimestamp()));
        }
        out.writeObject("SUCCESS");
        out.writeObject(rows);
        out.flush();
    }

    private void sendMyHash(ObjectInputStream in, ObjectOutputStream out) throws Exception {
        Object usnObj = in.readObject();
        String usn = usnObj == null ? null : usnObj.toString();
        BlockchainService.Block block = blockchainService.findBlockByUsn(usn);
        if (block == null) {
            out.writeObject("NOTFOUND");
        } else {
            out.writeObject(block.getChash() + "$" + BlockchainService.formatTimestamp(block.getTimestamp()));
        }
        out.flush();
    }

    private void sendTimestamp(ObjectInputStream in, ObjectOutputStream out) throws Exception {
        Object usnObj = in.readObject();
        String usn = usnObj == null ? null : usnObj.toString();
        BlockchainService.Block block = blockchainService.findBlockByUsn(usn);
        if (block == null) {
            out.writeObject("NOTFOUND");
        } else {
            out.writeObject(BlockchainService.formatTimestamp(block.getTimestamp()));
        }
        out.flush();
    }

    @PreDestroy
    public void stop() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (Exception ignored) {
        }
        executor.shutdownNow();
    }
}
