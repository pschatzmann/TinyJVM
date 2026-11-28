package java.util;

// A 128-bit identifier in the textual form 8-4-4-4-12 (RFC 4122). Random ids use java.util.Random.
/**
 * A 128-bit universally unique identifier, with its string form and random generation.
 */
public final class UUID implements Comparable<UUID> {
    private final long mostSigBits;
    private final long leastSigBits;

    public UUID(long mostSigBits, long leastSigBits) {
        this.mostSigBits = mostSigBits;
        this.leastSigBits = leastSigBits;
    }

    public static UUID randomUUID() {
        Random random = new Random(System.currentTimeMillis());
        long msb = (random.nextLong() & ~0xF000L) | 0x4000L;
        long lsb = (random.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
        return new UUID(msb, lsb);
    }

    public static UUID fromString(String name) {
        String[] parts = name.split("-");
        if (parts.length != 5) throw new IllegalArgumentException("Invalid UUID string: " + name);
        long msb = (Long.parseLong(parts[0], 16) << 32) | (Long.parseLong(parts[1], 16) << 16)
                | Long.parseLong(parts[2], 16);
        long lsb = (Long.parseLong(parts[3], 16) << 48) | Long.parseLong(parts[4], 16);
        return new UUID(msb, lsb);
    }

    public long getMostSignificantBits() { return mostSigBits; }

    public long getLeastSignificantBits() { return leastSigBits; }

    public int version() {
        return (int) ((mostSigBits >> 12) & 0x0f);
    }

    private static String digits(long val, int digits) {
        long hi = 1L << (digits * 4);
        return Long.toHexString(hi | (val & (hi - 1))).substring(1);
    }

    public String toString() {
        return digits(mostSigBits >> 32, 8) + "-" + digits(mostSigBits >> 16, 4) + "-"
                + digits(mostSigBits, 4) + "-" + digits(leastSigBits >> 48, 4) + "-"
                + digits(leastSigBits, 12);
    }

    public int hashCode() {
        long hilo = mostSigBits ^ leastSigBits;
        return ((int) (hilo >> 32)) ^ (int) hilo;
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof UUID)) return false;
        UUID id = (UUID) obj;
        return mostSigBits == id.mostSigBits && leastSigBits == id.leastSigBits;
    }

    public int compareTo(UUID val) {
        if (mostSigBits != val.mostSigBits) return mostSigBits < val.mostSigBits ? -1 : 1;
        if (leastSigBits != val.leastSigBits) return leastSigBits < val.leastSigBits ? -1 : 1;
        return 0;
    }
}
