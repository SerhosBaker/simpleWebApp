package ru.smarkov.demo.kafkalab;

public record LabSendRequest(
        String topic,
        Integer sizeMb,
        boolean compressible,
        String compression,
        Integer maxRequestSize,
        String acks,
        Boolean idempotent,
        Integer bufferMemory,
        Boolean paced,
        Long bytesPerSecond
) {

    public LabSendRequest {
        topic = topic == null ? "lab.topic" : topic;
        sizeMb = sizeMb == null ? 1 : sizeMb;
    }
}
