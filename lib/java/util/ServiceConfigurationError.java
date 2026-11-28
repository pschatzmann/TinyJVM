package java.util;

// A service provider could not be loaded (java.util.ServiceConfigurationError).
public class ServiceConfigurationError extends Error {
    public ServiceConfigurationError(String message) {
        super(message);
    }

    public ServiceConfigurationError(String message, Throwable cause) {
        super(message, cause);
    }
}
