import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// Log4j Core with a log4j2.properties file (a console appender with a pattern that has no timestamp, a root
// logger at INFO, and a logger with its own level). The file is written to the working directory and removed
// after the run; the configuration is found through log4j.configurationFile.
public class Log4jPropertiesTest {
    public static void main(String[] args) throws Exception {
        System.setProperty("log4j2.disable.jmx", "true");
        File file = new File("log4jprops-test.properties");
        Writer out = new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
        out.write("status = error\n"
                + "name = Props\n"
                + "appender.console.type = Console\n"
                + "appender.console.name = STDOUT\n"
                + "appender.console.layout.type = PatternLayout\n"
                + "appender.console.layout.pattern = %level %logger - %msg%n\n"
                + "rootLogger.level = info\n"
                + "rootLogger.appenderRef.stdout.ref = STDOUT\n"
                + "logger.quiet.name = props.quiet\n"
                + "logger.quiet.level = error\n");
        out.close();
        System.setProperty("log4j.configurationFile", file.getAbsolutePath());

        Logger log = LogManager.getLogger("props.app");
        log.debug("not shown");
        log.info("info {} and {}", "a", 2);
        log.warn("warn line");
        Logger quiet = LogManager.getLogger("props.quiet");
        quiet.warn("quiet warn");
        quiet.error("quiet error");
        System.out.println("done");
        file.delete();
    }
}
