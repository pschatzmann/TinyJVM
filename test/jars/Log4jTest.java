import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.apache.logging.log4j.ThreadContext;
import org.apache.logging.log4j.message.ParameterizedMessage;
import org.apache.logging.log4j.message.SimpleMessage;

// Log4j 2 API: levels, parameterised messages, markers and the thread context. Only the API jar is used, and
// no logger is created: without a logging implementation on the class path the API reports its status on
// stderr with a time, which would differ between runs.
public class Log4jTest {
    public static void main(String[] args) {
        System.out.println(Level.toLevel("warn") + " " + Level.INFO.isMoreSpecificThan(Level.WARN) + " " + Level.ERROR.intLevel());
        System.out.println(Level.WARN.isInRange(Level.ERROR, Level.DEBUG) + " " + Level.forName("CUSTOM", 350));

        System.out.println(new ParameterizedMessage("hello {} {}", "big", 42).getFormattedMessage());
        System.out.println(new ParameterizedMessage("100% done {}", "ok").getFormattedMessage());
        System.out.println(new SimpleMessage("plain").getFormattedMessage());

        Marker m = MarkerManager.getMarker("AUDIT");
        System.out.println(m.getName() + " " + MarkerManager.getMarker("AUDIT").equals(m));

        ThreadContext.put("user", "ann");
        System.out.println(ThreadContext.get("user") + " " + ThreadContext.containsKey("user") + " " + ThreadContext.getContext());
        ThreadContext.clearMap();
        System.out.println(ThreadContext.get("user") + " " + ThreadContext.isEmpty());
    }
}
