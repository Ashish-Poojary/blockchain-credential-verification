package dbconnection;

import com.studentcertificate.utils.ConfigReader;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Dbconnection {

    public static Connection getConnection() throws SQLException {
        return createConnection();
    }

    private static Connection createConnection() throws SQLException {
        return DriverManager.getConnection(
                ConfigReader.getDatabaseUrl(),
                ConfigReader.getDatabaseUser(),
                ConfigReader.getDatabasePassword()
        );
    }
}