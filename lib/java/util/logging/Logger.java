package java.util.logging;

// Minimal Logger: records at WARNING and above go to System.err, the rest are
// dropped. There are no handlers, filters or configuration files.
/**
 * Logs messages for a named component.
 */
public class Logger {
    private static final java.util.Map<String, Logger> loggers = new java.util.HashMap<String, Logger>();
    private final String name;
    private Level level = Level.INFO;

    protected Logger(String name) {
        this.name = name;
    }

    public static synchronized Logger getLogger(String name) {
        Logger logger = loggers.get(name);
        if (logger == null) {
            logger = new Logger(name);
            loggers.put(name, logger);
        }
        return logger;
    }

    public static Logger getGlobal() {
        return getLogger("global");
    }

    public static Logger getAnonymousLogger() {
        return new Logger(null);
    }

    public String getName() {
        return name;
    }

    public void setLevel(Level newLevel) {
        level = newLevel;
    }

    public Level getLevel() {
        return level;
    }

    public boolean isLoggable(Level target) {
        return target.intValue() >= level.intValue() && level != Level.OFF;
    }

    public void log(Level lvl, String msg) {
        log(lvl, msg, (Throwable) null);
    }

    public void log(Level lvl, String msg, Throwable thrown) {
        if (!isLoggable(lvl)) return;
        if (lvl.intValue() < Level.WARNING.intValue()) return;
        System.err.println(lvl.getName() + ": " + msg);
        if (thrown != null) System.err.println(thrown.toString());
    }

    public void severe(String msg) { log(Level.SEVERE, msg); }
    public void warning(String msg) { log(Level.WARNING, msg); }
    public void info(String msg) { log(Level.INFO, msg); }
    public void config(String msg) { log(Level.CONFIG, msg); }
    public void fine(String msg) { log(Level.FINE, msg); }
    public void finer(String msg) { log(Level.FINER, msg); }
    public void finest(String msg) { log(Level.FINEST, msg); }

    public void log(Level lvl, String msg, Object param1) {
        log(lvl, param1 == null ? msg : msg + " " + param1);
    }

    public void log(Level lvl, String msg, Object[] params) {
        log(lvl, msg);
    }

    public void log(Level lvl, java.util.function.Supplier<String> msgSupplier) {
        if (isLoggable(lvl)) log(lvl, msgSupplier.get());
    }

    public void log(Level lvl, Throwable thrown, java.util.function.Supplier<String> msgSupplier) {
        if (isLoggable(lvl)) log(lvl, msgSupplier.get(), thrown);
    }

    public void logp(Level lvl, String sourceClass, String sourceMethod, String msg) {
        log(lvl, msg);
    }

    public void logp(Level lvl, String sourceClass, String sourceMethod, String msg, Object param1) {
        log(lvl, msg, param1);
    }

    public void logp(Level lvl, String sourceClass, String sourceMethod, String msg, Throwable thrown) {
        log(lvl, msg, thrown);
    }

    public void entering(String sourceClass, String sourceMethod) {
        log(Level.FINER, "ENTRY " + sourceClass + " " + sourceMethod);
    }

    public void entering(String sourceClass, String sourceMethod, Object param1) {
        log(Level.FINER, "ENTRY " + sourceClass + " " + sourceMethod);
    }

    public void exiting(String sourceClass, String sourceMethod) {
        log(Level.FINER, "RETURN " + sourceClass + " " + sourceMethod);
    }

    public void exiting(String sourceClass, String sourceMethod, Object result) {
        log(Level.FINER, "RETURN " + sourceClass + " " + sourceMethod);
    }

    public void throwing(String sourceClass, String sourceMethod, Throwable thrown) {
        log(Level.FINER, "THROW " + sourceClass + " " + sourceMethod, thrown);
    }

    public void severe(java.util.function.Supplier<String> msgSupplier) { log(Level.SEVERE, msgSupplier); }
    public void warning(java.util.function.Supplier<String> msgSupplier) { log(Level.WARNING, msgSupplier); }
    public void info(java.util.function.Supplier<String> msgSupplier) { log(Level.INFO, msgSupplier); }
    public void config(java.util.function.Supplier<String> msgSupplier) { log(Level.CONFIG, msgSupplier); }
    public void fine(java.util.function.Supplier<String> msgSupplier) { log(Level.FINE, msgSupplier); }
    public void finer(java.util.function.Supplier<String> msgSupplier) { log(Level.FINER, msgSupplier); }
    public void finest(java.util.function.Supplier<String> msgSupplier) { log(Level.FINEST, msgSupplier); }

    public Logger getParent() {
        return null;
    }
}
