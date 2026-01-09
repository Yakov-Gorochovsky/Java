package com.example.udp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.Iterator;

public class UdpServer {
    private static final Logger logger = LoggerFactory.getLogger(UdpServer.class);
    private static final int BUFFER_SIZE = 65535;

    private final int port;
    private final EncryptionService encryptionService;
    private WorkerExecutor workerExecutor;
    private volatile boolean running;
    private Selector selector;
    private DatagramChannel channel;

    public UdpServer(int port, EncryptionService encryptionService) {
        this.port = port;
        this.encryptionService = encryptionService;
    }

    public void start() throws IOException {
        selector = Selector.open();
        channel = DatagramChannel.open();
        channel.configureBlocking(false);
        channel.bind(new InetSocketAddress(port));
        channel.register(selector, SelectionKey.OP_READ);

        int cores = Runtime.getRuntime().availableProcessors();
        workerExecutor = new WorkerExecutor(cores * 2, encryptionService, channel);

        running = true;
        logger.info("UDP Server started on port {}", port);

        ByteBuffer buffer = ByteBuffer.allocateDirect(BUFFER_SIZE);

        try {
            while (running && !Thread.currentThread().isInterrupted()) {
                if (selector.select() == 0)
                    continue;

                Iterator<SelectionKey> iter = selector.selectedKeys().iterator();
                while (iter.hasNext()) {
                    SelectionKey key = iter.next();
                    iter.remove();

                    if (key.isReadable()) {
                        handleRead((DatagramChannel) key.channel(), buffer);
                    }
                }
            }
        } catch (IOException e) {
            if (running) {
                logger.error("Selector error", e);
            }
        } finally {
            closeResources();
        }
    }

    private void handleRead(DatagramChannel channel, ByteBuffer buffer) {
        try {
            buffer.clear();
            SocketAddress source = channel.receive(buffer);
            if (source != null) {
                buffer.flip();
                workerExecutor.submit(buffer, source);
            }
        } catch (IOException e) {
            logger.error("Error receiving packet", e);
        }
    }

    public void stop() {
        running = false;
        if (selector != null) {
            selector.wakeup();
        }
    }

    private void closeResources() {
        try {
            if (selector != null)
                selector.close();
            if (channel != null)
                channel.close();
            if (workerExecutor != null)
                workerExecutor.shutdown();
        } catch (Exception e) {
            logger.error("Error closing resources", e);
        }
    }
}
