
package cs.toronto.edu;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class LoginPage {

    private static JFrame create_frame() {
        JFrame frame = new JFrame("StockSocialNetwork - Login");
        frame.setSize(420, 280);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        return frame;
    }

    public static void open_page() {
        SwingUtilities.invokeLater(() -> open_page(create_frame()));
    }

    public static void open_page(JFrame frame) {

        frame.setTitle("StockSocialNetwork - Login");
        frame.getContentPane().removeAll();

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 5, 8, 5);

        JLabel title = new JLabel("StockSocialNetwork", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1;

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Email:"), gbc);

        JTextField emailField = new JTextField(18);
        gbc.gridx = 1;
        panel.add(emailField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Password:"), gbc);

        JPasswordField passwordField = new JPasswordField(18);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        JButton loginButton = new JButton("Login");
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        panel.add(loginButton, gbc);

        loginButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            int password_length = passwordField.getPassword().length;
            int password_hash = Arrays.hashCode(passwordField.getPassword());

            if (email.isEmpty() || password_length == 0) {
                JOptionPane.showMessageDialog(frame, "Please enter your email and password.");
                return;
            }

            AuthService authService = new AuthService();

            try {
                int accountID = authService.Login(email, password_hash);

                if (accountID != -1) {
                    // JOptionPane.showMessageDialog(frame, "Login successful!");
                    frame.dispose();
                    MainPage.open_page(accountID);
                }
                else {
                    JOptionPane.showMessageDialog(frame, "Invalid email or password.");
                }

            }
            catch (SQLException ex) {
                JOptionPane.showMessageDialog(frame, "Database error: " + ex.getMessage());
            }
            finally {
                passwordField.setText("");
            }
        });

        JLabel registerLabel = new JLabel(
            "<html>Don't have an account? <a href=''>Register here</a></html>",
            SwingConstants.CENTER
        );

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        panel.add(registerLabel, gbc);

        registerLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));

        registerLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                RegisterPage.open_page(frame);
            }
        });

        frame.getRootPane().setDefaultButton(loginButton);
        frame.add(panel);
        
        frame.revalidate();
        frame.repaint();
        frame.setVisible(true);
    }
}
