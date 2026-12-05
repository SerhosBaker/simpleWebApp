package ru.smarkov.demo.kafkalab;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/lab")
@RequiredArgsConstructor
public class LabController {

    private final LabKafkaConfig labKafkaConfig;

    @PostMapping("/send")
    public LabSendResult send(@RequestBody LabSendRequest req) {
        String value = buildValue(req.sizeMb(), req.compressible());
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);

        if (Boolean.TRUE.equals(req.paced())) {
            long rate = req.bytesPerSecond() == null ? 1_000_000L : req.bytesPerSecond();
            ByteRateLimiter limiter = new ByteRateLimiter(rate, rate);
            long start = System.nanoTime();
            try {
                limiter.acquire(bytes.length);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return new LabSendResult(false, "InterruptedException", bytes.length, elapsedMs(start));
            }
            return new LabSendResult(true, null, bytes.length, elapsedMs(start));
        }

        try (KafkaProducer<String, String> producer = labKafkaConfig.buildProducer(req)) {
            ProducerRecord<String, String> record = new ProducerRecord<>(req.topic(), value);
            long start = System.nanoTime();
            producer.send(record).get();
            return new LabSendResult(true, null, bytes.length, elapsedMs(start));
        } catch (Exception e) {
            return new LabSendResult(false, e.getClass().getSimpleName() + ": " + e.getMessage(), bytes.length, 0);
        }
    }

    @GetMapping("/consume")
    public List<String> consume(@RequestParam(defaultValue = "lab.topic") String topic,
                                @RequestParam(defaultValue = "5") int max) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, labKafkaConfig.bootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "lab-consumer-" + UUID.randomUUID());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");

        List<String> out = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(topic));
            consumer.poll(Duration.ofMillis(200));
            for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(1000))) {
                if (out.size() >= max) {
                    break;
                }
                out.add("offset=" + r.offset()
                        + " valueBytes=" + r.value().getBytes(StandardCharsets.UTF_8).length);
            }
        }
        return out;
    }

    private long elapsedMs(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }

    private String buildValue(int sizeMb, boolean compressible) {
        int sizeBytes = sizeMb * 1024 * 1024;
        char[] chars = new char[sizeBytes];
        if (compressible) {
            Arrays.fill(chars, 'A');
        } else {
            Random r = new Random(42);
            for (int i = 0; i < sizeBytes; i++) {
                chars[i] = (char) ('a' + r.nextInt(26));
            }
        }
        return new String(chars);
    }
}
