
package cs.toronto.edu;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class OpenStockListPage {

    public static void loadReviews(JDialog dialog, JPanel reviewsListPanel, int listID, int accountID, String visibility, boolean isOwner){
        //load reviews
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try{
            conn = DatabaseUtil.connect();
            stmt = conn.createStatement();

            //Account(AccountID, Username)
            //Reviews(AccountID, ListID, Text)
            String sql = "SELECT Username, Text, r.AccountID "+
            "FROM Account AS a JOIN Reviews AS r ON a.accountID = r.accountID "+
            "WHERE r.ListID = " + listID;

            if (!isOwner && !visibility.equals("public")) {
                sql += " AND r.AccountID = " + accountID;
            }
            sql += ";";

            rs = stmt.executeQuery(sql);

            reviewsListPanel.removeAll();
            while(rs.next()){
                String username = rs.getString("Username");
                String review = rs.getString("Text");
                int reviewerID = rs.getInt("AccountID");

                JPanel reviewRow = new JPanel(new BorderLayout(10, 0));

                JTextArea reviewText = new JTextArea(username + ": " + review, 3, 20);
                reviewText.setEditable(false);
                reviewText.setLineWrap(true);
                reviewText.setWrapStyleWord(true);

                reviewRow.add(new JScrollPane(reviewText), BorderLayout.CENTER);

                if(isOwner || reviewerID == accountID){
                    JButton deleteButton = new JButton("Delete Comment");
                    reviewRow.add(deleteButton, BorderLayout.EAST);

                    deleteButton.addActionListener(e -> {
                        int confirm = JOptionPane.showConfirmDialog(dialog,
                        "Are you sure you want to delete this review?",
                        "Delete Review", JOptionPane.YES_NO_OPTION);

                        if(confirm != JOptionPane.YES_OPTION){
                            return;
                        }

                        Connection deleteconn = null;
                        Statement deletestmt = null;
                        try{
                            deleteconn = DatabaseUtil.connect();
                            deletestmt = deleteconn.createStatement();

                            String deleteSql = "DELETE FROM Reviews "+
                            "WHERE ListID = " + listID + " AND AccountID = " + reviewerID +
                            " AND (AccountID = " + accountID +
                            " OR EXISTS (" +   //stock list owner
                            "SELECT * FROM StockList " +
                            "WHERE ListID = " + listID + " AND AccountID = " + accountID + "));";

                            int deleters = deletestmt.executeUpdate(deleteSql);
                            if(deleters <= 0){
                                JOptionPane.showMessageDialog(dialog, "Review not found or permission denied.");
                                return;
                            }

                            loadReviews(dialog, reviewsListPanel, listID, accountID, visibility, isOwner);
                            JOptionPane.showMessageDialog(dialog, "Review deleted");
                        }
                        catch (SQLException ex) {
                            System.err.print(ex);
                            JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                        }
                        finally {
                            try {
                                if (deletestmt != null) deletestmt.close();
                                if (deleteconn != null) deleteconn.close();
                            }
                            catch (SQLException ex) {
                                System.err.print(ex);
                                JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                            }
                        }
                    });
                }

                reviewRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, reviewRow.getPreferredSize().height));
                reviewsListPanel.add(reviewRow);
            }

            reviewsListPanel.revalidate();
            reviewsListPanel.repaint();
        }
        catch (SQLException ex) {
            System.err.print(ex);
            JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
        }
        finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            }
            catch (SQLException ex) {
                System.err.print(ex);
                JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
            }
        }
    }
    public static void openStockListPage(JFrame parent, int listID, String listName, int accountID, String ownerUsername,
         String visibility, boolean isOwner) {

        JDialog dialog = new JDialog(parent, "Open Stock List", true);
        dialog.setSize(650, 600);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new BorderLayout());

        // Stock list information
        JLabel nameLabel = new JLabel(listName, JLabel.LEFT);
        JLabel ownerLabel = new JLabel("Owner: " + ownerUsername, JLabel.CENTER);
        JLabel visibilityLabel = new JLabel(visibility, JLabel.RIGHT);

        JPanel infoPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        infoPanel.add(nameLabel);
        infoPanel.add(ownerLabel);
        infoPanel.add(visibilityLabel);

        // Stocks table
        String[] columns = {"Symbol", "Shares"};

        DefaultTableModel stockModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable stockTable = new JTable(stockModel);
        stockTable.setRowHeight(28);

        JScrollPane stockScrollPane = new JScrollPane(stockTable);

        JPanel stocksPanel = new JPanel(new BorderLayout(10, 10));
        stocksPanel.add(new JLabel("Stocks in This List:"), BorderLayout.NORTH);
        stocksPanel.add(stockScrollPane, BorderLayout.CENTER);

        //load stockpanel
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try{
            conn = DatabaseUtil.connect();
            stmt = conn.createStatement();
            //StockList(ListID, AccountID, Visibility, Name)
            //InList(ListID, Symbol, Shares)
            String sql = "SELECT Symbol, Shares "+
            "FROM Inlist "+
            "WHERE ListId = " + listID + ";";

            rs = stmt.executeQuery(sql);
            while(rs.next()){
                String symbol = rs.getString("Symbol");
                int shares = rs.getInt("Shares");
                
                stockModel.addRow(new Object[]{symbol, shares});
            }
        }
        catch (SQLException ex) {
            System.err.print(ex);
            JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
        }
        finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            }
            catch (SQLException ex) {
                System.err.print(ex);
                JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
            }
        }

        //owner can edit stocks
        if(isOwner){
            JTextField symbolField = new JTextField(10);
            JTextField sharesField = new JTextField(5);

            JButton addButton = new JButton("Add Stock");
            JButton removeButton = new JButton("Remove Selected");

            JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            addPanel.add(new JLabel("Symbol: "));
            addPanel.add(symbolField);

            addPanel.add(new JLabel("Shares: "));
            addPanel.add(sharesField);
            
            addPanel.add(addButton);

            JPanel stockButtonsPanel = new JPanel(new BorderLayout());
            stockButtonsPanel.add(addPanel, BorderLayout.NORTH);
            stockButtonsPanel.add(removeButton, BorderLayout.SOUTH);

            stocksPanel.add(stockButtonsPanel, BorderLayout.SOUTH);

            addButton.addActionListener(e -> {
                String symbol = symbolField.getText().trim().toUpperCase();
                String sharesText = sharesField.getText().trim();

                if (!symbol.matches("[a-zA-Z]+") || symbol.length() > 10) {
                    JOptionPane.showMessageDialog(dialog, "Symbol can only contain letters and length can not exceed 10");
                    return;
                }

                Connection addconn = null;
                Statement addstmt = null;
                ResultSet addrs = null;
                try{
                    int shares = Integer.parseInt(sharesText);
                    if(shares <= 0) {
                        JOptionPane.showMessageDialog(dialog, "Shares should be bigger than 0");
                        return;
                    }
                    addconn = DatabaseUtil.connect();
                    addstmt = addconn.createStatement();

                    //StockList(ListID, AccountID, Visibility, Name)
                    //InList(ListID, Symbol, Shares)
                    //check validity
                    String validSql = "SELECT COUNT(*) "+
                    "FROM Stocks "+
                    "WHERE Symbol = '" + symbol + "';";

                    addrs = addstmt.executeQuery(validSql);
                    if(addrs.next()){
                        if(addrs.getInt(1)<=0){
                            JOptionPane.showMessageDialog(dialog, "Stock symbol not found.");
                            return;
                        }
                    }
                    addrs.close();
                    addrs = null;

                    String duplicateSql = "SELECT COUNT(*) "+
                    "FROM InList "+
                    "WHERE Symbol = '" + symbol + "' AND ListID = "+ listID + ";";

                    addrs = addstmt.executeQuery(duplicateSql);
                    if(addrs.next()){
                        if(addrs.getInt(1) > 0){
                            JOptionPane.showMessageDialog(dialog, "Stock already exists if you want to change the shares delete the previous one and add the new total shares");
                            return;
                        }
                    }

                    //StockList(ListID, AccountID, Visibility, Name)
                    //InList(ListID, Symbol, Shares)
                    String sql = "INSERT INTO InList(ListID, Symbol, Shares) "+
                    "Values (" + listID + ", '" + symbol + "', " + shares + ");";

                    int addresult = addstmt.executeUpdate(sql);
                    if(addresult <= 0){
                        JOptionPane.showMessageDialog(dialog, "Database error");
                        return;
                    }

                    stockModel.addRow(new Object[]{symbol, shares});                    
                    JOptionPane.showMessageDialog(dialog, "Stock has added into Stock list");
                    
                    symbolField.setText("");
                    sharesField.setText("");
                }
                catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(dialog, "Invalid number of shares.");
                }
                catch (SQLException ex) {
                    System.err.print(ex);
                    JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (addrs != null) addrs.close();
                        if (addstmt != null) addstmt.close();
                        if (addconn != null) addconn.close();
                    }
                    catch (SQLException ex) {
                        System.err.print(ex);
                        JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                    }
                }
            });

            removeButton.addActionListener(e -> {
                int selectedRow = stockTable.getSelectedRow();

                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(dialog, "Please select a stock.");
                    return;
                }

                Connection removeconn = null;
                Statement removestmt = null;
                try{
                    int removers;
                    removeconn = DatabaseUtil.connect();
                    removestmt = removeconn.createStatement();
                    
                    //StockList(ListID, AccountID, Visibility, Name)
                    //InList(ListID, Symbol, Shares)
                    String selectedsymbol = stockModel.getValueAt(selectedRow, 0).toString();

                    String sql = "DELETE FROM InList "+
                    "WHERE ListID = "+ listID + " AND Symbol= '" + selectedsymbol + "';";
                    
                    removers = removestmt.executeUpdate(sql);
                    if(removers <= 0){
                        JOptionPane.showMessageDialog(dialog, "Database error: ");
                        return;
                    }
                    stockModel.removeRow(selectedRow);
                        JOptionPane.showMessageDialog(dialog, "This stock : " + selectedsymbol + " Has been removed from this stock list");

                }
                catch (SQLException ex) {
                        System.err.print(ex);
                        JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                    }
                    finally {
                        try {
                            if (removestmt != null) removestmt.close();
                            if (removeconn != null) removeconn.close();
                        }
                        catch (SQLException ex) {
                            System.err.print(ex);
                            JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                        }
                    }

                });
        }

        JPanel reviewsPanel = new JPanel(new BorderLayout(10, 10));
        reviewsPanel.add(new JLabel("Reviews:"), BorderLayout.NORTH);

        JPanel reviewsListPanel = new JPanel();
        reviewsListPanel.setLayout(new BoxLayout(reviewsListPanel, BoxLayout.Y_AXIS));

        reviewsPanel.add(new JScrollPane(reviewsListPanel), BorderLayout.CENTER);

        // Load reviews
        loadReviews(dialog, reviewsListPanel, listID, accountID, visibility, isOwner);
        JTextArea reviewInput = new JTextArea(3, 20);
        reviewInput.setLineWrap(true);
        reviewInput.setWrapStyleWord(true);

        JButton submitButton = new JButton("Submit Review");
        JButton editButton = new JButton ("Edit Review");

        JPanel reviewInputPanel = new JPanel(new BorderLayout(5, 5));
        reviewInputPanel.add(
            new JScrollPane(reviewInput),
            BorderLayout.CENTER
        );
        JPanel reviewButtonsPanel = new JPanel(new FlowLayout());

        reviewButtonsPanel.add(submitButton);
        reviewButtonsPanel.add(editButton);

        reviewInputPanel.add(reviewButtonsPanel, BorderLayout.SOUTH);

        reviewsPanel.add(reviewInputPanel, BorderLayout.SOUTH);

        submitButton.addActionListener(e -> {
            String review = reviewInput.getText().trim();

            if(review.isEmpty()){
                JOptionPane.showMessageDialog(dialog, "Review can not be empty");
                return;
            }
            if(review.length() > 4000) {
                JOptionPane.showMessageDialog(dialog, "Review can not be more than 4000 characters.");
                return;
            }
            //ADD SQL
            Connection submitconn = null;
            Statement submitstmt = null;
            try{
                submitconn = DatabaseUtil.connect();
                submitstmt = submitconn.createStatement();
                //Account(AccountID, Username)
                //Reviews(AccountID, ListID, Text)

                //revies can have ' so change it to '' 
                String safeReview = review.replace("'", "''");

                String sql = "INSERT INTO Reviews(AccountID, ListID, Text) "+
                "SELECT " + accountID + ", " + listID + ", '" + safeReview + "' "+
                "WHERE NOT EXISTS (" + //only 1 review per account
                "SELECT * " +
                "FROM Reviews " +
                "WHERE AccountID = " + accountID + " AND ListID = "+listID+");";
                
                int submitrs = submitstmt.executeUpdate(sql);
                if(submitrs <= 0){
                    JOptionPane.showMessageDialog(dialog, "You can only make 1 review per stock list");
                    return;
                }
                
                loadReviews(dialog, reviewsListPanel, listID, accountID, visibility, isOwner);
                reviewInput.setText("");
                JOptionPane.showMessageDialog(dialog, "Review has submitted");
            }
            catch (SQLException ex) {
                    System.err.print(ex);
                    JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (submitstmt != null) submitstmt.close();
                        if (submitconn != null) submitconn.close();
                    }
                    catch (SQLException ex) {
                        System.err.print(ex);
                        JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                    }
                }
        });

        editButton.addActionListener(e -> {
          String review = reviewInput.getText().trim();

            if(review.isEmpty()){
                JOptionPane.showMessageDialog(dialog, "Review can not be empty");
                return;
            }
            if(review.length() > 4000) {
                JOptionPane.showMessageDialog(dialog, "Review can not be more than 4000 characters.");
                return;
            }
            //ADD SQL
            Connection submitconn = null;
            Statement submitstmt = null;
            try{
                submitconn = DatabaseUtil.connect();
                submitstmt = submitconn.createStatement();
                //Account(AccountID, Username)
                //Reviews(AccountID, ListID, Text)

                //revies can have ' so change it to '' 
                String safeReview = review.replace("'", "''");

                String sql = "UPDATE Reviews "+
                "SET Text = '" + safeReview + "' "+
                "WHERE AccountID = " + accountID + " AND ListID = " + listID + ";";
                
                int submitrs = submitstmt.executeUpdate(sql);
                if(submitrs <= 0){
                    JOptionPane.showMessageDialog(dialog, "You have not reviewed this list yet.");
                    return;
                }
                
                loadReviews(dialog, reviewsListPanel, listID, accountID, visibility, isOwner);
                reviewInput.setText("");
                JOptionPane.showMessageDialog(dialog, "Review updated");
            }
            catch (SQLException ex) {
                    System.err.print(ex);
                    JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (submitstmt != null) submitstmt.close();
                        if (submitconn != null) submitconn.close();
                    }
                    catch (SQLException ex) {
                        System.err.print(ex);
                        JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage());
                    }
                }
        });

        JButton closeButton = new JButton("Close");

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.add(closeButton);

        closeButton.addActionListener(e ->{
            dialog.dispose();
        });

        JPanel contentPanel = new JPanel(new BorderLayout(10, 15));
        contentPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel centerPanel = new JPanel(new GridLayout(2, 1, 10, 20));
        centerPanel.add(stocksPanel);
        centerPanel.add(reviewsPanel);

        contentPanel.add(infoPanel, BorderLayout.NORTH);
        contentPanel.add(centerPanel, BorderLayout.CENTER);
        contentPanel.add(bottomPanel, BorderLayout.SOUTH);

        dialog.add(contentPanel, BorderLayout.CENTER);
        dialog.setVisible(true);
    }
}
