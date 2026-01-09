package com.example;

import com.example.udp.EncryptionService;
import com.example.udp.UdpServer;

public class App {
    public static void main(String[] args) {
        int port = 8080;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number");
            }
        }

        try {
            EncryptionService encryptionService = new EncryptionService();
            UdpServer server = new UdpServer(port, encryptionService);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Shutting down server...");
                server.stop();
            }));

            server.start();
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
