package cs.toronto.edu;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DatabaseUtil {

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:postgresql://localhost:5432/mydb", "postgres", "postgres" );
    }
    
    public static String get_username(int account_id) throws SQLException {
        String sql = "SELECT username FROM account WHERE accountid = ?;";
        Connection db = connect();
        PreparedStatement statement = db.prepareStatement(sql);
        statement.setInt(1, account_id);

        ResultSet result = statement.executeQuery();
        if (result.next()) return result.getString("username");
        return "";
    }
    
    public static String get_username(int account_id, String _default) {
        try {
            String sql = "SELECT username FROM account WHERE accountid = ?;";
            Connection db = connect();
            PreparedStatement statement = db.prepareStatement(sql);
            statement.setInt(1, account_id);

            ResultSet result = statement.executeQuery();
            if (result.next()) return result.getString("username");
            return _default;
        }
        catch (SQLException ex) {
            System.err.println(ex);
        }
        return _default;
    }

    public static String get_portfolio_name(int portfolio_id) throws SQLException {
        String sql = "SELECT name FROM portfolio WHERE portfolioid = ?;";
        Connection db = connect();
        PreparedStatement statement = db.prepareStatement(sql);
        statement.setInt(1, portfolio_id);

        ResultSet result = statement.executeQuery();
        if (result.next()) return result.getString("name");
        return "";
    }

    public static String get_portfolio_name(int portfolio_id, String _default) {
        try {
            String sql = "SELECT name FROM portfolio WHERE portfolioid = ?;";
            Connection db = connect();
            PreparedStatement statement = db.prepareStatement(sql);
            statement.setInt(1, portfolio_id);

            ResultSet result = statement.executeQuery();
            if (result.next()) return result.getString("name");
            return _default;
        }
        catch (SQLException ex) {
            System.err.println(ex);
        }
        return _default;
    }

    public static float get_portfolio_cash(int portfolio_id) {
        try {
            String sql = "SELECT cash FROM portfolio WHERE portfolioid = ?;";
            Connection db = connect();
            PreparedStatement statement = db.prepareStatement(sql);
            statement.setInt(1, portfolio_id);

            ResultSet result = statement.executeQuery();
            if (result.next()) return result.getFloat("cash");
            return 0f;
        }
        catch (SQLException ex) {
            System.err.println(ex);
        }
        return 0f;
    }

}
