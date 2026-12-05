package ru.smarkov.demo.kafkalab;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class LabKafkaConfig {

    @Value("${kafka.lab.bootstrap-servers}")
    private String bootstrapServers;

    public String bootstrapServers() {
        return bootstrapServers;
    }

    public KafkaProducer<String, String> buildProducer(LabSendRequest req) {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        if (req.compression() != null) {
            props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, req.compression());
        }
        if (req.maxRequestSize() != null) {
            props.put(ProducerConfig.MAX_REQUEST_SIZE_CONFIG, req.maxRequestSize());
        }
        if (req.acks() != null) {
            props.put(ProducerConfig.ACKS_CONFIG, req.acks());
        }
        if (req.idempotent() != null) {
            props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, req.idempotent());
        }
        if (req.bufferMemory() != null) {
            props.put(ProducerConfig.BUFFER_MEMORY_CONFIG, req.bufferMemory());
        }
        return new KafkaProducer<>(props);
    }
}
