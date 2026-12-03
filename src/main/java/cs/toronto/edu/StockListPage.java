
package cs.toronto.edu;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

public class StockListPage {

    public static void stockListPage(int accountID) {

        SwingUtilities.invokeLater(() -> {

            JFrame frame = new JFrame("StockSocialNetwork - Stock Lists");
            frame.setSize(700, 450);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setLayout(new BorderLayout());

            JButton backButton = new JButton("Back to Menu");
            JButton createButton = new JButton("Create Stock List");

            backButton.addActionListener(e -> {
                frame.dispose();
                MainPage.mainPage(accountID);
            });

            JButton myListsButton = new JButton("My Lists");
            JButton sharedButton = new JButton("Shared With Me");
            JButton publicButton = new JButton("Public Lists");

            createButton.addActionListener(e -> {
                CreateStockListPage.createStockListPage(frame, accountID);
                myListsButton.doClick();
            });

            JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 10, 0));

            buttonPanel.add(myListsButton);
            buttonPanel.add(sharedButton);
            buttonPanel.add(publicButton);

            JPanel myListsPanel = new JPanel();
            myListsPanel.setLayout(new BoxLayout(myListsPanel, BoxLayout.Y_AXIS));

            JPanel sharedPanel = new JPanel();
            sharedPanel.setLayout(new BoxLayout(sharedPanel, BoxLayout.Y_AXIS));

            JPanel publicPanel = new JPanel();
            publicPanel.setLayout(new BoxLayout(publicPanel, BoxLayout.Y_AXIS));

            CardLayout cardLayout = new CardLayout();
            JPanel cards = new JPanel(cardLayout);

            cards.add(new JScrollPane(myListsPanel), "myLists");
            cards.add(new JScrollPane(sharedPanel), "shared");
            cards.add(new JScrollPane(publicPanel), "public");

            myListsButton.addActionListener(e -> {
                //load user's stock lists
                //load public stock
                Connection conn = null;
                Statement stmt = null;
                ResultSet rs = null;
                try{
                    conn = Database.connect();
                    stmt = conn.createStatement();

                    //StockList(ListID, AccountID, Visibility, Name)
                    //Account(AccountID, Username)
                    //need account name, visibility Listname, listId

                    String sql = "SELECT l.Name, l.ListID, l.Visibility, a.Username " +
                    "FROM StockList AS l JOIN Account AS a ON l.AccountID = a.AccountID " +
                    "WHERE l.AccountID = " + accountID + ";";
                    rs = stmt.executeQuery(sql);
                    
                    myListsPanel.removeAll();
                    
                    while(rs.next()){
                        JPanel row = new JPanel(new BorderLayout());
            
                        String listname = rs.getString("Name");
                        int listID = rs.getInt("ListID");
                        String visibility = rs.getString("Visibility");
                        String username = rs.getString("Username");

                        JLabel listNameLabel = new JLabel(listname);
                        JLabel visibilityLabel = new JLabel(visibility, JLabel.CENTER);

                        JButton editListButton = new JButton("Edit Stock List");
                        JButton openListButton = new JButton("Open Stock List");

                        JPanel actionsPanel = new JPanel(new GridLayout(1, 2, 5, 0));

                        actionsPanel.add(editListButton);
                        actionsPanel.add(openListButton);

                        row.add(listNameLabel, BorderLayout.WEST);
                        row.add(visibilityLabel, BorderLayout.CENTER);
                        row.add(actionsPanel, BorderLayout.EAST);
                        
                        editListButton.addActionListener(l -> {
                            EditStockListPage.editStockListPage(frame, accountID, listID, listname, visibility);
                            myListsButton.doClick();
                        });
                        //FLAG
                        openListButton.addActionListener(l -> {
                        OpenStockListPage.openStockListPage(frame, listID, listname, accountID, username, visibility, true);
                    });
                        myListsPanel.add(row);
                    }
                    myListsPanel.revalidate();
                    myListsPanel.repaint();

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
                cardLayout.show(cards, "myLists");
            });

            sharedButton.addActionListener(e -> {
                //load shared stock lists
                //StockList(ListID, AccountID, Visibility, Name)
                //Account(AccountID, Username)
                //Shared(AccountID, ListID)
                Connection conn = null;
                Statement stmt = null;
                ResultSet rs = null;

                try{
                    conn = Database.connect();
                    stmt = conn.createStatement();

                    //StockList(ListID, AccountID, Visibility, Name)
                    //Account(AccountID, Username)
                    //Shared(AccountID, ListID)
                    String sql = "SELECT a.Username, l.Name, l.listID , l.Visibility " +
                    "FROM ((Shared AS s JOIN StockList AS l ON s.ListID = l.ListID) JOIN Account AS a ON a.AccountID = l.AccountID) " +
                    "WHERE s.AccountID = " + accountID + ";";

                    rs = stmt.executeQuery(sql);
                    sharedPanel.removeAll();
                    
                    while(rs.next()){
                        JPanel row = new JPanel(new BorderLayout());

                        String username = rs.getString("Username");
                        String listname = rs.getString("Name");
                        int listID = rs.getInt("ListID");
                        String visibility = rs.getString("Visibility");

                        JLabel usernameLabel = new JLabel("Shared by " + username, JLabel.CENTER);
                        JLabel listNameLabel = new JLabel(listname);
                        JButton openListButton = new JButton("Open Stock List");

                        row.add(listNameLabel, BorderLayout.WEST);
                        row.add(usernameLabel, BorderLayout.CENTER);
                        row.add(openListButton, BorderLayout.EAST);
                        //FLAG
                        openListButton.addActionListener(l -> {
                            OpenStockListPage.openStockListPage(frame, listID, listname, accountID, username, visibility, false);
                        });
                        sharedPanel.add(row);
                    }
                    sharedPanel.revalidate();
                    sharedPanel.repaint();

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
                cardLayout.show(cards, "shared");
            });

            publicButton.addActionListener(e -> {
                //load public stock
                Connection conn = null;
                Statement stmt = null;
                ResultSet rs = null;

                try{
                    conn = Database.connect();
                    stmt = conn.createStatement();

                    //StockList(ListID, AccountID, Visibility, Name)
                    //Account(AccountID, Username)
                    //need account name, visibility Listname, listId
                    String sql = "SELECT a.Username, l.Name, l.ListID, l.Visibility, l.AccountID " +
                    "FROM StockList AS l JOIN Account AS a ON l.AccountID = a.AccountID " +
                    "WHERE l.Visibility = 'public';";

                    rs = stmt.executeQuery(sql);
                    publicPanel.removeAll();
                    
                    while(rs.next()){
                        JPanel row = new JPanel(new BorderLayout());

                        String visibility = rs.getString("Visibility");
                        
                        if(visibility.equals("public")){
                            String username = rs.getString("Username");
                            String listname = rs.getString("Name");
                            int listID = rs.getInt("ListID");
                            int ownerID = rs.getInt("AccountID");

                            boolean isOwner;
                            if(ownerID == accountID){
                                isOwner = true;
                            }
                            else{
                                isOwner = false;
                            }

                            JLabel usernameLabel = new JLabel("Created by " + username, JLabel.CENTER);
                            JLabel listNameLabel = new JLabel(listname);
                            JButton openListButton = new JButton("Open Stock List");

                            row.add(listNameLabel, BorderLayout.WEST);
                            row.add(usernameLabel, BorderLayout.CENTER);
                            row.add(openListButton, BorderLayout.EAST);
                            //FLAG
                            openListButton.addActionListener(l -> {
                                OpenStockListPage.openStockListPage(frame, listID, listname, accountID, username, visibility, isOwner);
                            });
                        }
                        publicPanel.add(row);
                    }
                    publicPanel.revalidate();
                    publicPanel.repaint();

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
                cardLayout.show(cards, "public");
            });

            JPanel topButtonPanel = new JPanel(new BorderLayout(10, 0));

            topButtonPanel.add(backButton, BorderLayout.WEST);
            topButtonPanel.add(createButton, BorderLayout.EAST);

            JPanel topPanel = new JPanel(new BorderLayout(0, 10));

            topPanel.add(topButtonPanel, BorderLayout.NORTH);
            topPanel.add(buttonPanel, BorderLayout.SOUTH);

            frame.add(topPanel, BorderLayout.NORTH);
            frame.add(cards, BorderLayout.CENTER);

            frame.setVisible(true);
            myListsButton.doClick();
        });
    }
}
