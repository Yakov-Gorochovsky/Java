package com.example.udp;

import com.example.udp.proto.PacketProto;
import com.google.protobuf.InvalidProtocolBufferException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class WorkerExecutor {
    private static final Logger logger = LoggerFactory.getLogger(WorkerExecutor.class);

    private final ExecutorService threadPool;
    private final EncryptionService encryptionService;
    private final DatagramChannel channel;

    public WorkerExecutor(int poolSize, EncryptionService encryptionService, DatagramChannel channel) {
        this.threadPool = Executors.newFixedThreadPool(poolSize);
        this.encryptionService = encryptionService;
        this.channel = channel;
    }

    public void submit(ByteBuffer buffer, SocketAddress source) {
        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);

        threadPool.submit(() -> processPacket(data, source));
    }

    private void processPacket(byte[] encryptedData, SocketAddress source) {
        try {
            byte[] decrypted = encryptionService.decrypt(encryptedData);
            PacketProto.PacketMessage message = PacketProto.PacketMessage.parseFrom(decrypted);

            PacketData pojo = new PacketData(message.getId(), message.getTimestamp());

            doWork(pojo);

            PacketProto.PacketMessage responseProto = PacketProto.PacketMessage.newBuilder()
                    .setId("RESPONSE_" + pojo.getId())
                    .setTimestamp(System.currentTimeMillis())
                    .setPayload("Processed: " + pojo.getId())
                    .build();

            byte[] responseBytes = responseProto.toByteArray();
            byte[] encryptedResponse = encryptionService.encrypt(responseBytes);

            ByteBuffer responseBuffer = ByteBuffer.wrap(encryptedResponse);

            synchronized (channel) {
                channel.send(responseBuffer, source);
            }

        } catch (InvalidProtocolBufferException e) {
            logger.error("Failed to parse Protobuf", e);
        } catch (IOException e) {
            logger.error("Failed to send response", e);
        } catch (Exception e) {
            logger.error("Error processing packet", e);
        }
    }

    private void doWork(PacketData data) {
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        logger.info("Processed packet: id={}, ts={}", data.getId(), data.getTimestamp());
    }

    public void shutdown() {
        threadPool.shutdown();
        try {
            if (!threadPool.awaitTermination(5, TimeUnit.SECONDS)) {
                threadPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            threadPool.shutdownNow();
        }
    }
}
