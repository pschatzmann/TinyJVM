package java.util;

// A point in time, in milliseconds since the epoch (java.util.Date, without the
// deprecated calendar accessors).
/**
 * A point in time, stored as milliseconds since January 1, 1970 UTC. The calendar is Gregorian at a fixed offset.
 */
public class Date implements Comparable<Date> {
    private long fastTime;

    public Date() {
        this(System.currentTimeMillis());
    }

    public Date(long date) {
        fastTime = date;
    }

    public long getTime() {
        return fastTime;
    }

    public void setTime(long time) {
        fastTime = time;
    }

    // Deprecated accessors, in the default time zone (UTC on TinyJVM).
    private int[] local() {
        return CivilTime.fields(fastTime, TimeZone.getDefault().getOffset(fastTime));
    }

    public int getYear() { return local()[0] - 1900; }
    public int getMonth() { return local()[1] - 1; }
    public int getDate() { return local()[2]; }
    public int getHours() { return local()[3]; }
    public int getMinutes() { return local()[4]; }
    public int getSeconds() { return local()[5]; }

    public boolean before(Date when) {
        return fastTime < when.fastTime;
    }

    public boolean after(Date when) {
        return fastTime > when.fastTime;
    }

    public int compareTo(Date anotherDate) {
        return fastTime < anotherDate.fastTime ? -1 : fastTime == anotherDate.fastTime ? 0 : 1;
    }

    public boolean equals(Object obj) {
        return obj instanceof Date && ((Date) obj).fastTime == fastTime;
    }

    public int hashCode() {
        return (int) fastTime ^ (int) (fastTime >>> 32);
    }
}
