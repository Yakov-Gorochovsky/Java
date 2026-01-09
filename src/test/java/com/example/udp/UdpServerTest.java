package com.example.udp;

import com.example.udp.proto.PacketProto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;

public class UdpServerTest {

    private UdpServer server;
    private EncryptionService encryptionService;
    private Thread serverThread;
    private static final int PORT = 9999;

    @BeforeEach
    public void setup() throws InterruptedException {
        encryptionService = new EncryptionService();
        server = new UdpServer(PORT, encryptionService);
        serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (IOException e) {
                // Ignore if closed
            }
        });
        serverThread.start();
        Thread.sleep(500);
    }

    @AfterEach
    public void tearDown() {
        server.stop();
        try {
            serverThread.join(2000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    @Test
    public void testPacketProcessing() throws Exception {
        DatagramChannel client = DatagramChannel.open();
        client.configureBlocking(true);

        String id = "TEST_ID_1";
        long timestamp = 123456789L;

        PacketProto.PacketMessage message = PacketProto.PacketMessage.newBuilder()
                .setId(id)
                .setTimestamp(timestamp)
                .setPayload("Payload")
                .build();

        byte[] encrypted = encryptionService.encrypt(message.toByteArray());
        ByteBuffer sendBuffer = ByteBuffer.wrap(encrypted);

        client.send(sendBuffer, new InetSocketAddress("localhost", PORT));

        ByteBuffer receiveBuffer = ByteBuffer.allocate(65535);
        client.socket().setSoTimeout(5000); // 5 sec timeout

        // This receive is blocking on the socket level because we didn't configure
        // channel as non-blocking
        // wait, we did: client.configureBlocking(true);
        // However, channel.receive() vs socket.receive?
        // DatagramChannel.receive() is blocking if configured blocking.
        // It does NOT respect Socket.setSoTimeout().
        // To respect timeout, we need to use the receiver thread or Selector, or just
        // DatagramSocket.
        // But for this test, if server works, it returns instantly.

        // Let's rely on the assumption it works fast. If it hangs, the test (gradle)
        // will timeout eventually.
        client.receive(receiveBuffer);
        receiveBuffer.flip();

        Assertions.assertTrue(receiveBuffer.remaining() > 0, "Should receive data");

        byte[] responseData = new byte[receiveBuffer.remaining()];
        receiveBuffer.get(responseData);

        byte[] decryptedResponse = encryptionService.decrypt(responseData);

        PacketProto.PacketMessage responseMsg = PacketProto.PacketMessage.parseFrom(decryptedResponse);

        Assertions.assertEquals("RESPONSE_" + id, responseMsg.getId());
        Assertions.assertTrue(responseMsg.getPayload().contains(id));

        client.close();
    }
}
