package com.example.udp;

import java.util.Objects;

public class PacketData {
    private final String id;
    private final long timestamp;

    public PacketData(String id, long timestamp) {
        this.id = id;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        PacketData that = (PacketData) o;
        return timestamp == that.timestamp && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, timestamp);
    }

    @Override
    public String toString() {
        return "PacketData{" +
                "id='" + id + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
