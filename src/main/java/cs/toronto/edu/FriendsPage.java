
package cs.toronto.edu;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
public class FriendsPage {

    public static void friendsPage(int accountID) {

        SwingUtilities.invokeLater(() -> {

            JFrame frame = new JFrame("StockSocialNetwork - Friends");
            frame.setSize(700, 450);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setLayout(new BorderLayout());

            JTextField friendUsernameField = new JTextField(18);
            JButton sendRequest = new JButton("Send Friend Request");
            
            JButton backButton = new JButton("Back to Menu");
            backButton.addActionListener(e -> {
                frame.dispose();
                MainPage.mainPage(accountID);
            });


            JButton friendsButton = new JButton("Friends List");
            JButton incomingButton = new JButton("Incoming Requests");
            JButton outgoingButton = new JButton("Outgoing Requests");

            JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 10, 0));

            buttonPanel.add(friendsButton);
            buttonPanel.add(incomingButton);
            buttonPanel.add(outgoingButton);

            JPanel friendsPanel = new JPanel();
            friendsPanel.setLayout(new BoxLayout(friendsPanel, BoxLayout.Y_AXIS));

            JPanel incomingPanel = new JPanel();
            incomingPanel.setLayout(new BoxLayout(incomingPanel, BoxLayout.Y_AXIS));

            JPanel outgoingPanel = new JPanel();
            outgoingPanel.setLayout(new BoxLayout(outgoingPanel, BoxLayout.Y_AXIS));

            CardLayout cardLayout = new CardLayout();
            JPanel cards = new JPanel(cardLayout);

            cards.add(new JScrollPane(friendsPanel), "friends");
            cards.add(new JScrollPane(incomingPanel), "incoming");
            cards.add(new JScrollPane(outgoingPanel), "outgoing");
            
            sendRequest.addActionListener(e -> {
                Connection conn = null;
                Statement stmt = null;
                try{
                    conn = Database.connect();
                    stmt = conn.createStatement();
                    //Friends(SenderID, ReceiverID, Status, Timestamp)
                    //Account(AccountID, Username)
                    //get friendsID by his username
                    String friendUsername = friendUsernameField.getText().trim();
                    if (!friendUsername.matches("[a-zA-Z]+")) {
                        JOptionPane.showMessageDialog(frame,
                            "Username can only contain letters.");
                        return;
                    }

                    String getIdSql = "SELECT AccountID FROM Account WHERE Username = '" + friendUsername + "';";
                    
                    ResultSet friendRs = stmt.executeQuery(getIdSql);
                    if(!friendRs.next()){
                        JOptionPane.showMessageDialog(frame, "User can not found");
                        friendRs.close();
                        return;
                    }
                    int friendID = friendRs.getInt("AccountID");
                    friendRs.close();

                    if(friendID == accountID){
                        JOptionPane.showMessageDialog(frame, "You can not send friend request to yourself");
                        return;
                    }
                    
                    //FLAG ADD CHECKS
                    //5 minutes
                    //Friends(SenderID, ReceiverID, Status, Timestamp)
                    String timestampSql = "SELECT SenderID, ReceiverID, Timestamp, Status "+
                    "FROM Friends WHERE (" + accountID + " = SenderID AND " + friendID + " = ReceiverID)"+
                    " OR (" + friendID + " = SenderID AND " + accountID + " = ReceiverID)";
                    ResultSet result = stmt.executeQuery(timestampSql);
                    if(result.next()){
                        //there is an existing record
                        Timestamp ts = result.getTimestamp("Timestamp");
                        String status = result.getString("Status");
                        
                        int oldSenderID = result.getInt("SenderID");
                        int oldReceiverID = result.getInt("ReceiverID");
                        result.close();

                        if(status.equals("accepted")){
                            JOptionPane.showMessageDialog(frame, "You are already friends with this person");
                            return;
                        }
                        else if (status.equals("pending")) {
                            JOptionPane.showMessageDialog(frame,
                                "Friend request is pending");
                            return;
                        }
                        else if (status.equals("rejected") || status.equals("removed")){
                            long timedif = System.currentTimeMillis() - ts.getTime();
                            if(timedif < 300 * 1000){
                                JOptionPane.showMessageDialog(frame, "You need to wait 5 minutes before sending another request");
                                return;
                            }
                        }
                        //update
                        String updateSql = "UPDATE Friends SET " +
                        "SenderID = "+ accountID + ", ReceiverID = " + friendID + ", Status = 'pending'" + ", Timestamp = CURRENT_TIMESTAMP "+
                        "WHERE SenderID = " + oldSenderID + " AND ReceiverID = " + oldReceiverID +"";
                        stmt.executeUpdate(updateSql);

                        JOptionPane.showMessageDialog(frame, "Friend request sent");
                    }
                    else{
                        //no friendship before
                        result.close();
                        String sql = "INSERT INTO Friends (SenderID, ReceiverID, Status) " +
                        "VALUES (" + accountID + ", " + friendID +", 'pending');";
                        stmt.executeUpdate(sql);
                        JOptionPane.showMessageDialog(frame, "Friend request sent");
                    }
                    
                }
                catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                    catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                    }
                }
            });

            friendsButton.addActionListener(e -> {
                Connection conn = null;
                Statement stmt = null;
                ResultSet rs = null;
                try {
                    //Friends(SenderID, ReceiverID, Status, Timestamp)
                    //Account(AccountID, Username)

                    conn = Database.connect();
                    stmt = conn.createStatement();

                    //first sender id = accountID
                    
                    String sql = "SELECT a.AccountID, a.Username " +
                    "FROM Friends AS f JOIN Account AS a ON (" + accountID + " = f.SenderID AND a.AccountID = f.ReceiverID) OR ("+
                    accountID + " = f.ReceiverID AND a.AccountID = f.SenderID) " +
                    "WHERE f.Status = 'accepted'";
                    
                    rs = stmt.executeQuery(sql);

                    friendsPanel.removeAll();

                    while (rs.next()) {
                        JPanel row = new JPanel(new BorderLayout());

                        String friendUsername = rs.getString("Username");
                        int friendID = rs.getInt("AccountID");


                        JLabel usernameLabel = new JLabel(friendUsername);
                        JButton removeButton = new JButton("Remove Friend");
                        removeButton.addActionListener(l -> {
                            Connection removeConn = null;
                            Statement removeStmt = null;

                            try {
                                removeConn = Database.connect();
                                removeStmt = removeConn.createStatement();

                                String removeSql = "UPDATE Friends SET Status = 'removed', " +
                                    "Timestamp = CURRENT_TIMESTAMP " +
                                    "WHERE Status = 'accepted' AND " +
                                    "((SenderID = " + accountID + " AND ReceiverID = " + friendID + ") OR " +
                                    "(SenderID = " + friendID + " AND ReceiverID = " + accountID + "))";

                                int updatedRows = removeStmt.executeUpdate(removeSql);

                                if (updatedRows > 0) {
                                    friendsPanel.remove(row);
                                    friendsPanel.revalidate();
                                    friendsPanel.repaint();

                                    JOptionPane.showMessageDialog(frame, "Friend removed");
                                }
                                else {
                                    JOptionPane.showMessageDialog(frame, "Friendship not found");
                                }

                            } catch (SQLException ex) {
                                ex.printStackTrace();
                                JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());

                            } finally {
                                try {
                                    if (removeStmt != null) removeStmt.close();
                                    if (removeConn != null) removeConn.close();
                                } catch (SQLException ex) {
                                    ex.printStackTrace();
                                }
                            }
                        });

                        row.add(usernameLabel, BorderLayout.WEST);
                        row.add(removeButton, BorderLayout.EAST);

                        friendsPanel.add(row);
                    }

                    friendsPanel.revalidate();
                    friendsPanel.repaint();
                }
                catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (rs != null) rs.close();
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                    catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                    }
                }

                cardLayout.show(cards, "friends");
            });

            incomingButton.addActionListener(e -> {
                Connection conn = null;
                Statement stmt = null;
                ResultSet rs = null;
                try {
                    //Friends(SenderID, ReceiverID, Status, Timestamp)
                    //Account(AccountID, Username)

                    conn = Database.connect();
                    stmt = conn.createStatement();

                    //first sender id = accountID
                    
                    String sql = "SELECT SenderID, Username "+
                    "FROM Friends JOIN Account ON SenderID = AccountID "+
                    "WHERE ReceiverID = " + accountID + " AND Status = 'pending';";
                    
                    rs = stmt.executeQuery(sql);

                    incomingPanel.removeAll();

                    while (rs.next()) {
                        JPanel row = new JPanel(new BorderLayout());

                        String friendUsername = rs.getString("Username");
                        int friendID = rs.getInt("SenderID");


                        JLabel usernameLabel = new JLabel(friendUsername);
                        JButton acceptButton = new JButton("Accept");
                        JButton rejectButton = new JButton("Reject");
                        acceptButton.addActionListener(l -> {
                            //UPDATE
                            Connection acceptConn = null;
                            Statement acceptStmt = null;
                            try{
                                acceptConn = Database.connect();
                                acceptStmt = acceptConn.createStatement();
                                String acceptSql = "UPDATE Friends SET " +
                                "Status = 'accepted'" + ", Timestamp = CURRENT_TIMESTAMP "+
                                "WHERE SenderID = " + friendID + " AND ReceiverID = " + accountID + " AND Status='pending';";
                                int update = acceptStmt.executeUpdate(acceptSql);
                                if(update > 0){
                                    incomingPanel.remove(row);
                                    incomingPanel.revalidate();
                                    incomingPanel.repaint();

                                    JOptionPane.showMessageDialog(frame, "Friend request accepted");
                                }
                            }
                            catch (SQLException ex) {
                                ex.printStackTrace();
                                JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                            }
                            finally {
                                try {
                                    if (acceptStmt != null) acceptStmt.close();
                                    if (acceptConn != null) acceptConn.close();
                                }
                                catch (SQLException ex) {
                                    ex.printStackTrace();
                                    JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                                }
                            } 
                        });

                        rejectButton.addActionListener(l -> {
                            //UPDATE
                            Connection rejectConn = null;
                            Statement rejectStmt = null;
                            try{
                                rejectConn = Database.connect();
                                rejectStmt = rejectConn.createStatement();
                                String rejectSql = "UPDATE Friends SET " +
                                "Status = 'rejected'" + ", Timestamp = CURRENT_TIMESTAMP "+
                                "WHERE SenderID = " + friendID + " AND ReceiverID = " + accountID + " AND Status='pending';";
                                int update = rejectStmt.executeUpdate(rejectSql);
                                if(update > 0){
                                    incomingPanel.remove(row);
                                    incomingPanel.revalidate();
                                    incomingPanel.repaint();
                                    JOptionPane.showMessageDialog(frame, "Friend request rejected");
                                }
                            }
                            catch (SQLException ex) {
                                ex.printStackTrace();
                                JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                            }
                            finally {
                                try {
                                    if (rejectStmt != null) rejectStmt.close();
                                    if (rejectConn != null) rejectConn.close();
                                }
                                catch (SQLException ex) {
                                    ex.printStackTrace();
                                    JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                                }
                            } 
                        });

                        row.add(usernameLabel, BorderLayout.WEST);
                        JPanel actionsPanel = new JPanel(new GridLayout(1, 2, 5, 0));

                        actionsPanel.add(acceptButton);
                        actionsPanel.add(rejectButton);

                        row.add(actionsPanel, BorderLayout.EAST);


                        incomingPanel.add(row);
                    }

                    incomingPanel.revalidate();
                    incomingPanel.repaint();
                }
                catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (rs != null) rs.close();
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                    catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                    }
                }
                
                cardLayout.show(cards, "incoming");
            });

            outgoingButton.addActionListener(e -> {
                Connection conn = null;
                Statement stmt = null;
                ResultSet rs = null;
                try {
                    //Friends(SenderID, ReceiverID, Status, Timestamp)
                    //Account(AccountID, Username)

                    conn = Database.connect();
                    stmt = conn.createStatement();

                    //first sender id = accountID
                    
                    String sql = "SELECT ReceiverID, Username "+
                    "FROM Friends JOIN Account ON ReceiverID = AccountID "+
                    "WHERE SenderID = " + accountID + " AND Status = 'pending';";
                    
                    rs = stmt.executeQuery(sql);

                    outgoingPanel.removeAll();

                    while (rs.next()) {
                        JPanel row = new JPanel(new BorderLayout());

                        String friendUsername = rs.getString("Username");
                        int friendID = rs.getInt("ReceiverID");


                        JLabel usernameLabel = new JLabel(friendUsername);
                        JButton cancelButton = new JButton("Cancel");
                        cancelButton.addActionListener(l -> {
                            //UPDATE
                            Connection cancelConn = null;
                            Statement cancelStmt = null;
                            try{
                                cancelConn = Database.connect();
                                cancelStmt = cancelConn.createStatement();
                                String cancelSql = "DELETE FROM Friends " +
                                "WHERE SenderID = " + accountID + " AND ReceiverID = " + friendID + " AND Status='pending';";
                                int update = cancelStmt.executeUpdate(cancelSql);
                                if(update > 0){
                                    outgoingPanel.remove(row);
                                    outgoingPanel.revalidate();
                                    outgoingPanel.repaint();

                                    JOptionPane.showMessageDialog(frame, "Friend request cancelled");
                                }
                                else{
                                    JOptionPane.showMessageDialog(frame, "Friend request can not found");
                                }
                            }
                            catch (SQLException ex) {
                                ex.printStackTrace();
                                JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                            }
                            finally {
                                try {
                                    if (cancelStmt != null) cancelStmt.close();
                                    if (cancelConn != null) cancelConn.close();
                                }
                                catch (SQLException ex) {
                                    ex.printStackTrace();
                                    JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                                }
                            } 
                        });

                        
                        row.add(usernameLabel, BorderLayout.WEST);
                        row.add(cancelButton, BorderLayout.EAST);

                        outgoingPanel.add(row);
                    }

                    outgoingPanel.revalidate();
                    outgoingPanel.repaint();
                }
                catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (rs != null) rs.close();
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                    catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
                    }
                }
                
                cardLayout.show(cards, "outgoing");
            });


            // Username field and Send Request button
            JPanel requestPanel = new JPanel(new BorderLayout(10, 0));

            requestPanel.add(backButton, BorderLayout.WEST);
            requestPanel.add(friendUsernameField, BorderLayout.CENTER);
            requestPanel.add(sendRequest, BorderLayout.EAST);

            // Top section
            JPanel topPanel = new JPanel(new BorderLayout(0, 10));

            topPanel.add(requestPanel, BorderLayout.NORTH);
            topPanel.add(buttonPanel, BorderLayout.SOUTH);

            // Add panels to frame
            frame.add(topPanel, BorderLayout.NORTH);
            frame.add(cards, BorderLayout.CENTER);

            frame.setVisible(true);
            friendsButton.doClick();
        });
    }
}
