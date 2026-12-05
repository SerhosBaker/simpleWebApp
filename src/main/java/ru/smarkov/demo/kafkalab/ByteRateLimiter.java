package ru.smarkov.demo.kafkalab;

/**
 * Простой token-bucket лимитер по байтам: пополняется со скоростью bytesPerSecond,
 * допускает всплеск до burstBytes. acquire(bytes) блокирует, пока не накопится объём.
 */
public final class ByteRateLimiter {

    private final long bytesPerSecond;
    private final long burstBytes;

    private long available;
    private long lastNanos;

    public ByteRateLimiter(long bytesPerSecond, long burstBytes) {
        this.bytesPerSecond = bytesPerSecond;
        this.burstBytes = burstBytes;
        this.available = burstBytes;
        this.lastNanos = System.nanoTime();
    }

    public synchronized void acquire(long bytes) throws InterruptedException {
        while (true) {
            refill();
            if (available >= bytes) {
                available -= bytes;
                return;
            }
            long waitNanos = (bytes - available) * 1_000_000_000L / bytesPerSecond;
            long now = System.nanoTime();
            long target = now + waitNanos;
            if (target > now) {
                Thread.sleep((target - now) / 1_000_000, (int) ((target - now) % 1_000_000));
            }
        }
    }

    private void refill() {
        long now = System.nanoTime();
        long elapsed = now - lastNanos;
        if (elapsed > 0) {
            long add = elapsed * bytesPerSecond / 1_000_000_000L;
            available = Math.min(burstBytes, available + add);
            lastNanos = now;
        }
    }
}
