
package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthService {

    public boolean Login(String email, String password) throws SQLException {

        String sql = "SELECT AccountID FROM Login WHERE Email = ? AND Password = ?";
        try (Connection conn = Database.connect();
            PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            stmt.setString(2, password);

            try (ResultSet rs = stmt.executeQuery()) {
                if(rs.next()){
                    int accountID = rs.getInt("AccountID");
                    return true;
                }
                return false;
            }
        }
    }

    public boolean Register(String email, String password, String username) throws SQLException {
        String accountSql = "INSERT INTO Account (Username) VALUES (?) RETURNING AccountID";
        String loginSql = "INSERT INTO Login (AccountID, Email, Password) VALUES (?,?,?)";

        try (Connection conn = Database.connect()){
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
                    stmt.setString(3, password);
                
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

