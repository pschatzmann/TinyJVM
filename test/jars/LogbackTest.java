import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

public class LogbackTest {
    public static void main(String[] args) {
        LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
        Logger root = ctx.getLogger(Logger.ROOT_LOGGER_NAME);
        root.setLevel(Level.DEBUG);
        ListAppender<ILoggingEvent> list = new ListAppender<ILoggingEvent>();
        list.setContext(ctx);
        list.start();
        root.detachAndStopAllAppenders();
        root.addAppender(list);
        Logger log = (Logger) LoggerFactory.getLogger("probe.app");
        log.debug("debug {}", 1);
        log.info("info {} and {}", "a", 2);
        log.warn("warn line");
        log.error("error line", new RuntimeException("cause"));
        log.trace("not shown");
        for (ILoggingEvent e : list.list) {
            System.out.println(e.getLevel() + " " + e.getLoggerName() + " - " + e.getFormattedMessage());
        }
        System.out.println("provider " + LoggerFactory.getILoggerFactory().getClass().getSimpleName());
        System.out.println("done");
    }
}
