package java.nio.file.attribute;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

// A file time (java.nio.file.attribute.FileTime).
public final class FileTime implements Comparable<FileTime> {
    private final long millis;

    private FileTime(long millis) {
        this.millis = millis;
    }

    public static FileTime from(long value, TimeUnit unit) {
        return new FileTime(unit.toMillis(value));
    }

    public static FileTime fromMillis(long value) {
        return new FileTime(value);
    }

    public static FileTime from(Instant instant) {
        return new FileTime(instant.toEpochMilli());
    }

    public long toMillis() {
        return millis;
    }

    public String toString() {
        return toInstant().toString();
    }

    public long to(TimeUnit unit) {
        return unit.convert(millis, TimeUnit.MILLISECONDS);
    }

    public Instant toInstant() {
        return Instant.ofEpochMilli(millis);
    }

    public int compareTo(FileTime other) {
        return millis < other.millis ? -1 : (millis == other.millis ? 0 : 1);
    }

    public boolean equals(Object obj) {
        return obj instanceof FileTime && ((FileTime) obj).millis == millis;
    }

    public int hashCode() {
        return (int) (millis ^ (millis >>> 32));
    }
}
