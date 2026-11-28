import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configurator;
import org.apache.logging.log4j.core.config.builder.api.ConfigurationBuilder;
import org.apache.logging.log4j.core.config.builder.api.ConfigurationBuilderFactory;
import org.apache.logging.log4j.core.config.builder.impl.BuiltConfiguration;

// Log4j Core: a configuration built in code (a console appender with a pattern that has no timestamp, and the
// root logger at INFO), then logging through the loggers of the context. Log4j's JMX support is disabled, as on
// a device without it. Only the console output is compared, so the output does not depend on the time.
public class Log4jCoreTest {
    public static void main(String[] args) {
        System.setProperty("log4j2.disable.jmx", "true");

        ConfigurationBuilder<BuiltConfiguration> builder = ConfigurationBuilderFactory.newConfigurationBuilder();
        builder.setStatusLevel(Level.ERROR);
        builder.add(builder.newAppender("STDOUT", "Console")
                .add(builder.newLayout("PatternLayout").addAttribute("pattern", "%level %logger - %msg%n")));
        builder.add(builder.newRootLogger(Level.INFO).add(builder.newAppenderRef("STDOUT")));
        Configurator.initialize(builder.build());

        Logger log = LogManager.getLogger("test.app");
        System.out.println("root enabled for info: " + log.isInfoEnabled());
        System.out.println("debug enabled: " + log.isDebugEnabled());
        log.debug("not shown {}", 1);
        log.info("info {} and {}", "a", 2);
        log.warn("warn line");
        log.error("error line");
        log.log(Level.WARN, "plain {}", "text");

        // A logger with its own level: its messages at INFO are not shown.
        Configurator.setLevel("test.quiet", Level.ERROR);
        Logger quiet = LogManager.getLogger("test.quiet");
        quiet.info("quiet info");
        quiet.error("quiet error");

        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        System.out.println("appenders: " + context.getConfiguration().getAppenders().keySet());
        System.out.println("done");
    }
}
