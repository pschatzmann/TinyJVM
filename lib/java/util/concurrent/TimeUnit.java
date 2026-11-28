package java.util.concurrent;

// A time unit and conversions between units (java.util.concurrent.TimeUnit).
/**
 * A time unit, such as seconds or milliseconds, for timeouts.
 */
public enum TimeUnit {
    NANOSECONDS(1L),
    MICROSECONDS(1000L),
    MILLISECONDS(1000000L),
    SECONDS(1000000000L),
    MINUTES(60000000000L),
    HOURS(3600000000000L),
    DAYS(86400000000000L);

    private final long nanos;

    TimeUnit(long nanos) {
        this.nanos = nanos;
    }

    private long scale(long duration, long unitNanos) {
        // Saturates instead of overflowing, as the JDK does.
        if (nanos == unitNanos) return duration;
        if (nanos > unitNanos) {
            long factor = nanos / unitNanos;
            if (duration > Long.MAX_VALUE / factor) return Long.MAX_VALUE;
            if (duration < Long.MIN_VALUE / factor) return Long.MIN_VALUE;
            return duration * factor;
        }
        return duration / (unitNanos / nanos);
    }

    public long convert(long sourceDuration, TimeUnit sourceUnit) {
        return sourceUnit.scale(sourceDuration, nanos);
    }

    public long toNanos(long duration) {
        return scale(duration, 1L);
    }

    public long toMicros(long duration) {
        return scale(duration, 1000L);
    }

    public long toMillis(long duration) {
        return scale(duration, 1000000L);
    }

    public long toSeconds(long duration) {
        return scale(duration, 1000000000L);
    }

    public long toMinutes(long duration) {
        return scale(duration, 60000000000L);
    }

    public long toHours(long duration) {
        return scale(duration, 3600000000000L);
    }

    public long toDays(long duration) {
        return scale(duration, 86400000000000L);
    }

    public void sleep(long timeout) throws InterruptedException {
        if (timeout > 0) Thread.sleep(toMillis(timeout));
    }
}
