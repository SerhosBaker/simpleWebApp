package ru.smarkov.demo.kafkalab;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ByteRateLimiterTest {

    private static final long RATE_BYTES_PER_SEC = 100_000L;
    private static final long ONE_BYTE_MS = 10L;

    @Test
    void givenNoBurst_whenAcquireHalfSecondOfBytes_thenBlocksAboutHalfSecond() throws InterruptedException {
        ByteRateLimiter limiter = new ByteRateLimiter(RATE_BYTES_PER_SEC, 0);

        long start = System.currentTimeMillis();
        limiter.acquire(RATE_BYTES_PER_SEC / 2);
        long elapsedMs = System.currentTimeMillis() - start;

        assertThat(elapsedMs).isBetween(400L, 1200L);
    }

    @Test
    void givenBurstAvailable_whenAcquireSmallChunk_thenReturnsImmediately() throws InterruptedException {
        ByteRateLimiter limiter = new ByteRateLimiter(RATE_BYTES_PER_SEC, RATE_BYTES_PER_SEC);

        long start = System.currentTimeMillis();
        limiter.acquire(ONE_BYTE_MS);
        long elapsedMs = System.currentTimeMillis() - start;

        assertThat(elapsedMs).isLessThan(200L);
    }

    @Test
    void givenFullBurst_whenAcquireExactlyBurst_thenReturnsImmediately() throws InterruptedException {
        ByteRateLimiter limiter = new ByteRateLimiter(RATE_BYTES_PER_SEC, RATE_BYTES_PER_SEC);

        long start = System.currentTimeMillis();
        limiter.acquire(RATE_BYTES_PER_SEC);
        long elapsedMs = System.currentTimeMillis() - start;

        assertThat(elapsedMs).isLessThan(200L);
    }
}
