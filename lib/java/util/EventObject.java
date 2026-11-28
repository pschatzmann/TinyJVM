package java.util;

// The base of the events of a source (java.util.EventObject).
/**
 * The base class of event objects, with the object that is the source of the event.
 */
public class EventObject {
    protected transient Object source;

    public EventObject(Object source) {
        if (source == null) {
            throw new IllegalArgumentException("null source");
        }
        this.source = source;
    }

    public Object getSource() {
        return source;
    }

    public String toString() {
        return getClass().getName() + "[source=" + source + "]";
    }
}
