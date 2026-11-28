package java.util;

// A service provider could not be loaded (java.util.ServiceConfigurationError).
/**
 * Thrown when a service provider cannot be loaded or instantiated.
 */
public class ServiceConfigurationError extends Error {
    public ServiceConfigurationError(String message) {
        super(message);
    }

    public ServiceConfigurationError(String message, Throwable cause) {
        super(message, cause);
    }
}
