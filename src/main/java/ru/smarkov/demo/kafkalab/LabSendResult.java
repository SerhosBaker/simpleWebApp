package ru.smarkov.demo.kafkalab;

public record LabSendResult(
        boolean ok,
        String error,
        long valueBytes,
        long elapsedMs
) {
}
