package java.sql;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

// Connects through the registered drivers (java.sql.DriverManager). The drivers register themselves when their
// classes are loaded, as in the JDK. There is no logging and no class-loader search.
public class DriverManager {
    private static final List<Driver> DRIVERS = new ArrayList<Driver>();

    private DriverManager() {
    }

    public static synchronized void registerDriver(Driver driver) throws SQLException {
        if (driver == null) throw new NullPointerException();
        DRIVERS.add(driver);
    }

    public static synchronized void deregisterDriver(Driver driver) throws SQLException {
        DRIVERS.remove(driver);
    }

    public static synchronized Driver getDriver(String url) throws SQLException {
        for (Driver d : DRIVERS) {
            if (d.acceptsURL(url)) return d;
        }
        throw new SQLException("No suitable driver", "08001");
    }

    public static Connection getConnection(String url, Properties info) throws SQLException {
        return getDriver(url).connect(url, info);
    }

    public static Connection getConnection(String url, String user, String password) throws SQLException {
        Properties p = new Properties();
        if (user != null) p.setProperty("user", user);
        if (password != null) p.setProperty("password", password);
        return getConnection(url, p);
    }

    public static Connection getConnection(String url) throws SQLException {
        return getConnection(url, new Properties());
    }
}
