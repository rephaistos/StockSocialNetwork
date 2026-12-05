
package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Pattern;

public class AuthService {

    public static Pattern email_pattern = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
    public static Pattern username_pattern = Pattern.compile("^[a-zA-Z0-9_ ]{3,}$");
    // public static Pattern password_pattern = Pattern.compile("^.{4,63}$");

    public static Boolean valid(String email, String username) {
        return (
            email_pattern.matcher(email).matches() &&
            username_pattern.matcher(username).matches()
        );
    }

    public int Login(String email, int password_hash) throws SQLException {

        String sql = "SELECT AccountID FROM Login WHERE Email = ? AND Password = ?";
        try (Connection conn = DatabaseUtil.connect();
            PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            stmt.setInt(2, password_hash);

            try (ResultSet rs = stmt.executeQuery()) {
                if(rs.next()){
                    int accountID = rs.getInt("AccountID");
                    return accountID;
                }
                return -1;
            }
        }
    }

    public boolean Register(String email, int password_hash, String username) throws SQLException {
        String accountSql = "INSERT INTO Account (Username) VALUES (?) RETURNING AccountID";
        String loginSql = "INSERT INTO Login (AccountID, Email, Password) VALUES (?,?,?)";

        if (!valid(email, username)) return false;

        try (Connection conn = DatabaseUtil.connect()){
            conn.setAutoCommit(false);
            
            try{
                int accountID;
                try(PreparedStatement stmt = conn.prepareStatement(accountSql)){
                    stmt.setString(1, username);
                    try(ResultSet rs = stmt.executeQuery()){
                        if(!rs.next()){
                            conn.rollback();
                            return false;
                        }
                        accountID = rs.getInt("AccountID");
                    }
                }

                try(PreparedStatement stmt = conn.prepareStatement(loginSql)){
                    stmt.setInt(1, accountID);
                    stmt.setString(2, email);
                    stmt.setInt(3, password_hash);
                
                    stmt.executeUpdate();
                    conn.commit();
                    return true;
                }
            }
            catch(SQLException e){
                conn.rollback();
                throw e;
            }
        }    
    }
}

