
package cs.toronto.edu;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

public class CreateStockListPage {

    public static void createStockListPage(JFrame parent, int accountID) {

        JDialog dialog = new JDialog(parent, "Create Stock List", true);
        dialog.setSize(450, 250);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new BorderLayout());

        JLabel nameLabel = new JLabel("Stock List Name:");
        JTextField nameField = new JTextField(20);

        JLabel visibilityLabel = new JLabel("Visibility:");
        String[] visibilityOptions = {"private", "public"};
        JComboBox<String> visibilityBox =
            new JComboBox<>(visibilityOptions);

        JButton createButton = new JButton("Create Stock List");

        createButton.addActionListener(e -> {
            String name = nameField.getText().trim();
            

            String visibility = (String)visibilityBox.getSelectedItem();

            if(name.isEmpty()){
                JOptionPane.showMessageDialog(dialog, "Name can not be empty");
                return;
            }
            else if(name.length() > 100) {
                JOptionPane.showMessageDialog(dialog, "Name is too big .");
                return;
            }
            else if(!name.matches("[a-zA-Z0-9 ]+")) {
                JOptionPane.showMessageDialog(dialog, "Username can only contain letters.");
                return;
            }
            //StockList(ListID, AccountID, Visibility, Name)
            Connection conn = null;
            Statement stmt = null;
            try{
                conn = Database.connect();
                stmt = conn.createStatement();
                
                String sql = "INSERT INTO StockList (AccountID, Visibility, Name) " +
                "VALUES (" + accountID + ", '" + visibility + "', '" + name + "');";

                int insert = stmt.executeUpdate(sql);
                if(insert <= 0){
                    JOptionPane.showMessageDialog(parent, "StockList can not added");
                    return;
                }

                JOptionPane.showMessageDialog(dialog, "Stock List added");
                dialog.dispose();
            }
            catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(parent, "Database error: " + ex.getMessage());
                }
                finally {
                    try {
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                    catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(parent, "Database error: " + ex.getMessage());
                    }
            }
        });

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 15));
        formPanel.setBorder(new EmptyBorder(25, 25, 25, 25));

        formPanel.add(nameLabel);
        formPanel.add(nameField);

        formPanel.add(visibilityLabel);
        formPanel.add(visibilityBox);

        formPanel.add(new JLabel(""));
        formPanel.add(createButton);

        dialog.add(formPanel, BorderLayout.CENTER);

        dialog.setVisible(true);
    }
}
