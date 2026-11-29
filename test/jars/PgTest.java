import java.sql.*;
import java.util.Properties;

// PostgreSQL JDBC driver (postgresql 42.7.4) against a server on 127.0.0.1:55432 (see the wiki page Tests: https://github.com/pschatzmann/TinyJVM/wiki/Tests).
public class PgTest {
    public static void main(String[] args) throws Exception {
        Properties p = new Properties();
        p.setProperty("user", "postgres");
        p.setProperty("password", "tjvm");
        Connection c = new org.postgresql.Driver().connect("jdbc:postgresql://127.0.0.1:55432/postgres", p);
        System.out.println("connected " + c.isValid(5));

        Statement st = c.createStatement();
        ResultSet rs = st.executeQuery("select 1 as n, 'hi'::text as s union all select 2, 'there'");
        while (rs.next()) {
            System.out.println("row " + rs.getInt("n") + " " + rs.getString("s"));
        }
        rs.close();

        PreparedStatement ps = c.prepareStatement("select ?::int * 3 as v, ?::text as t");
        ps.setInt(1, 14);
        ps.setString(2, "prepared");
        ResultSet pr = ps.executeQuery();
        pr.next();
        System.out.println("prepared " + pr.getInt("v") + " " + pr.getString("t"));
        pr.close();
        ps.close();

        try {
            st.executeQuery("select * from no_such_table");
        } catch (SQLException e) {
            System.out.println("error " + e.getSQLState() + " " + e.getMessage());
        }
        st.close();
        c.close();
        System.out.println("closed " + c.isClosed());
    }
}
