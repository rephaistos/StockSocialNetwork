
package cs.toronto.edu;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

public class EditStockListPage {

    public static void editStockListPage(JFrame parent, int accountID, int listID, String listname, String visibility) {

        JDialog dialog = new JDialog(parent, "Edit Stock List", true);
        dialog.setSize(500, 450);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new BorderLayout());

        JLabel nameLabel = new JLabel("Stock List Name:");
        JTextField nameField = new JTextField(listname);

        JLabel visibilityLabel = new JLabel("Visibility:");
        String[] visibilityOptions = {"private", "public"};
        JComboBox<String> visibilityBox =
            new JComboBox<>(visibilityOptions);
        visibilityBox.setSelectedItem(visibility);

        JPanel settingsPanel = new JPanel(new GridLayout(2, 2, 10, 15));

        settingsPanel.add(nameLabel);
        settingsPanel.add(nameField);
        settingsPanel.add(visibilityLabel);
        settingsPanel.add(visibilityBox);

        JLabel shareLabel = new JLabel("Share With User:");
        JTextField usernameField = new JTextField(20);
        JButton shareButton = new JButton("Share");

        JPanel shareInputPanel = new JPanel(new BorderLayout(10, 0));
        shareInputPanel.add(usernameField, BorderLayout.CENTER);
        shareInputPanel.add(shareButton, BorderLayout.EAST);

        JPanel shareTopPanel = new JPanel(new BorderLayout(0, 5));
        shareTopPanel.add(shareLabel, BorderLayout.NORTH);
        shareTopPanel.add(shareInputPanel, BorderLayout.CENTER);

        JPanel sharedUsersPanel = new JPanel();
        sharedUsersPanel.setLayout(
            new BoxLayout(sharedUsersPanel, BoxLayout.Y_AXIS)
        );

        JPanel sharedListPanel = new JPanel(new BorderLayout(0, 5));
        sharedListPanel.add(new JLabel("Shared Users:"), BorderLayout.NORTH);
        sharedListPanel.add(new JScrollPane(sharedUsersPanel), BorderLayout.CENTER);

        JPanel sharingPanel = new JPanel(new BorderLayout(0, 15));
        sharingPanel.add(shareTopPanel, BorderLayout.NORTH);
        sharingPanel.add(sharedListPanel, BorderLayout.CENTER);

        JButton saveButton = new JButton("Save Changes");
        JButton deleteButton = new JButton("Delete List");
        JButton cancelButton = new JButton("Cancel");

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightButtons.add(cancelButton);
        rightButtons.add(saveButton);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(deleteButton, BorderLayout.WEST);
        bottomPanel.add(rightButtons, BorderLayout.EAST);

        ArrayList<Integer> usersToAdd = new ArrayList<>();
        ArrayList<Integer> usersToRemove = new ArrayList<>();
        ArrayList<Integer> currentUsers = new ArrayList<>();

        shareButton.addActionListener(e -> {
            // Share stock list with user
            String sharedUsername = usernameField.getText().trim();
            //controls
            if (!sharedUsername.matches("[a-zA-Z]+")) {
               JOptionPane.showMessageDialog(dialog, "Invalid username.");
                return;
            }

            Connection conn = null;
            Statement stmt = null;
            ResultSet rs = null;
            int friendID; 
            try{
                conn = Database.connect();
                stmt = conn.createStatement();

                String nameSql = "SELECT Username "+
                "FROM Account "+
                "WHERE AccountID = " + accountID;

                String ownerUsername;
                rs = stmt.executeQuery(nameSql);
                if(rs.next()){
                    ownerUsername = rs.getString("Username");
                    if(sharedUsername.equals(ownerUsername)){
                        JOptionPane.showMessageDialog(dialog, "You can not share stock list with yourself");
                        return;
                    }
                }
                //Duplicate check
                //Account(AccountID, Username)
                //Shared(AccountID, ListID)
                String sql = "SELECT AccountID " +
                "FROM Account " +
                "WHERE Username = '" + sharedUsername + "';";

                rs = stmt.executeQuery(sql);
                if (!rs.next()) {
                    JOptionPane.showMessageDialog(dialog, "User not found.");
                    return;
                }

                friendID = rs.getInt("AccountID");
                if (currentUsers.contains(friendID)) {
                    JOptionPane.showMessageDialog(dialog, "You are already sharing this stock list with this person.");
                    return;
                }
                

                //Friend check
                String friendsSql = "SELECT EXISTS (" +
                "SELECT * FROM Friends AS f " +
                "JOIN Account AS a ON " +
                "((f.SenderID = "+ accountID +" AND f.ReceiverID = a.AccountID) OR " +
                "(f.ReceiverID = "+ accountID + " AND f.SenderID = a.AccountID)) " +
                "WHERE a.Username = '" +sharedUsername + "' " +
                "AND f.Status = 'accepted');";

                rs = stmt.executeQuery(friendsSql);
                if(rs.next()){
                    if(!rs.getBoolean(1)){
                        JOptionPane.showMessageDialog(dialog, "You can only share stock lists with your friends");
                        return;
                    }
                }
            }
            catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                    return;
            }
            finally {
                try {
                    if (rs != null) rs.close();
                    if (stmt != null) stmt.close();
                    if (conn != null) conn.close();
                }
                catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                }
            }
            

            JPanel row = new JPanel(new BorderLayout());
            if (!usersToRemove.remove(Integer.valueOf(friendID))) {
                usersToAdd.add(friendID);
            }

            currentUsers.add(friendID);

            JLabel sharedUsernameLabel = new JLabel(sharedUsername);
            JButton removeButton = new JButton("Remove");

            row.add(sharedUsernameLabel, BorderLayout.WEST);
            row.add(removeButton, BorderLayout.EAST);

            sharedUsersPanel.add(row);
            sharedUsersPanel.revalidate();
            sharedUsersPanel.repaint();

            removeButton.addActionListener(l -> {
                if (!usersToAdd.remove(Integer.valueOf(friendID))) {
                    usersToRemove.add(friendID);
                }

                currentUsers.remove(Integer.valueOf(friendID));

                sharedUsersPanel.remove(row);
                sharedUsersPanel.revalidate();
                sharedUsersPanel.repaint();
            });
        });

        saveButton.addActionListener(e -> {
            //update list name, visibility, users to add,remove
            Connection conn = null;
            Statement stmt = null;
            ResultSet rs = null;
            try{
                conn = Database.connect();
                stmt = conn.createStatement();

                //update list name and visibility
                //StockList(ListID, AccountID, Visibility, Name)
                //FLAG
                String listName = nameField.getText().trim();
                String selectedVisibility = visibilityBox.getSelectedItem().toString().trim();

                if (listName.isEmpty()) {
                    JOptionPane.showMessageDialog(dialog, "Name cannot be empty.");
                    return;
                }
                else if (listName.length() > 100) {
                    JOptionPane.showMessageDialog(dialog, "Name is too long.");
                    return;
                }
                else if (!listName.matches("[a-zA-Z0-9 ]+")) {
                    JOptionPane.showMessageDialog(dialog,
                        "Name can only contain letters, numbers and spaces.");
                    return;
                }

                String namevisSql = "UPDATE StockList " +
                    "SET Name = '" + listName + "', Visibility = '" + selectedVisibility + "' " +
                    "WHERE ListID = " + listID + " AND AccountID = " + accountID + ";";
                
                conn.setAutoCommit(false);
                int result = stmt.executeUpdate(namevisSql);

                if (result <= 0) {
                    conn.rollback();
                    JOptionPane.showMessageDialog(dialog, "Stock list could not be updated.");
                    return;
                }

                //SAVE and DELETE SHARED USERS 
                //Shared(AccountID, ListID)
                for (int friendID : usersToAdd) {
                    String sql = "INSERT INTO Shared (AccountID, ListID) "+
                    "Values ("+ friendID +", " + listID +");";
                    stmt.executeUpdate(sql);
                }

                for (int friendID : usersToRemove) {
                    String sql = "DELETE FROM Shared "+
                    "WHERE AccountID = "+ friendID+ " AND ListID = " + listID + ";" ;
                    stmt.executeUpdate(sql);
                }
                
                conn.commit();

                JOptionPane.showMessageDialog(dialog, "Stock list updated successfully.");
                dialog.dispose();

            }
            catch (SQLException ex) {
                    if(conn != null){
                        try{
                            conn.rollback();
                        }
                        catch(SQLException rollbackEx){
                            rollbackEx.printStackTrace();
                        }
                    }
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (rs != null) rs.close();
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                    catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                    }
                }
        });

        deleteButton.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog( dialog, "Are you sure you want to delete this stock list?",
                "Delete Stock List",
                JOptionPane.YES_NO_OPTION
            );

            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }

            Connection conn = null;
            Statement stmt = null;

            try{
                conn = Database.connect();
                stmt = conn.createStatement();

                //StockList(ListID, AccountID, Visibility, Name)
                String sql = "DELETE FROM StockList " +
                "WHERE AccountID = " + accountID + " AND ListID = " + listID + ";";

                int result = stmt.executeUpdate(sql);
                if(result > 0){
                    JOptionPane.showMessageDialog(dialog, "Stock list -" + listname + "- has been deleted");
                    dialog.dispose();
                }
                else {
                   JOptionPane.showMessageDialog(dialog, "Stock list can not be deleted.");
                }
            }
            catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                    catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                    }
                }
        });

        cancelButton.addActionListener(e -> {
            dialog.dispose();
        });

        JPanel mainPanel = new JPanel(new BorderLayout(10, 20));
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        mainPanel.add(settingsPanel, BorderLayout.NORTH);
        mainPanel.add(sharingPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        dialog.add(mainPanel, BorderLayout.CENTER);
        
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = Database.connect();
            stmt = conn.createStatement();

            String sql = "SELECT a.AccountID, a.Username " +
                "FROM Shared AS s JOIN Account AS a ON s.AccountID = a.AccountID " +
                "WHERE s.ListID = " + listID + ";";

            rs = stmt.executeQuery(sql);

            while (rs.next()) {
                String username = rs.getString("Username");
                int friendID = rs.getInt("AccountID");
                currentUsers.add(friendID);

                JPanel row = new JPanel(new BorderLayout());

                JLabel sharedUsernameLabel = new JLabel(username);
                JButton removeButton = new JButton("Remove");

                row.add(sharedUsernameLabel, BorderLayout.WEST);
                row.add(removeButton, BorderLayout.EAST);

                sharedUsersPanel.add(row);

                removeButton.addActionListener(e -> {
                    if (!usersToAdd.remove(Integer.valueOf(friendID))) {
                        usersToRemove.add(friendID);
                    }
                    currentUsers.remove(Integer.valueOf(friendID));

                    sharedUsersPanel.remove(row);
                    sharedUsersPanel.revalidate();
                    sharedUsersPanel.repaint();
                });
            }

            sharedUsersPanel.revalidate();
            sharedUsersPanel.repaint();
        }
        catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(dialog,
                "Database error: " + ex.getMessage());
        }
        finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            }
            catch (SQLException ex) {
                ex.printStackTrace();
            }
        }

        dialog.setVisible(true);
    }
}
