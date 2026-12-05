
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

    public class RegisterPage {

        private static String verify_entries(String email, int password_length, String username) {
            if (email.isEmpty()) return "Missing email!";
            if (password_length == 0) return "Missing password!";
            if (username.isEmpty()) return "Missing username!";
            if (!AuthService.email_pattern.matcher(email).matches()) return "Invalid email!";
            if (password_length < 4) return "Invalid password! (Need at least 4 characters)";
            if (password_length > 63) return "Invalid password! (Too long)";
            if (!AuthService.username_pattern.matcher(username).matches()) return "Invalid username! (Only use Numbers, Letters, _, Spaces)";
            return "";
        }     

        public static void open_page(JFrame frame) {

            frame.setTitle("StockSocialNetwork - Register");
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

            gbc.gridx = 0;
            gbc.gridy = 3;
            panel.add(new JLabel("Username:"), gbc);

            JTextField usernameField = new JTextField(18);
            gbc.gridx = 1;
            panel.add(usernameField, gbc);

            JButton registerButton = new JButton("Register");
            gbc.gridx = 0;
            gbc.gridy = 4;
            gbc.gridwidth = 2;
            panel.add(registerButton, gbc);

            registerButton.addActionListener(e -> {
                String email = emailField.getText().trim();
                String username = usernameField.getText().trim();
                int password_length = passwordField.getPassword().length;
                int password_hash = Arrays.hashCode(passwordField.getPassword());

                try {
                    String response = verify_entries(email, password_length, username);
                    if (!response.isEmpty()) {
                        JOptionPane.showMessageDialog(frame, response);
                        return;
                    }

                    AuthService authService = new AuthService();

                    boolean success = authService.Register(email, password_hash, username);

                    if (success) {
                        JOptionPane.showMessageDialog(frame, "Register successful!");
                        LoginPage.open_page(frame);
                    }
                    else {
                        JOptionPane.showMessageDialog(frame,"Register unsuccessful!");
                    }

                }
                catch (SQLException ex) {
                    JOptionPane.showMessageDialog(frame,"Database error: " + ex.getMessage());
                }
                finally {
                    passwordField.setText("");
                }
            });

            JLabel loginLabel = new JLabel(
                "<html>Already have an account? <a href=''>Login here</a></html>", 
                SwingConstants.CENTER);
            
            gbc.gridx = 0;
            gbc.gridy = 5;
            gbc.gridwidth = 2;
            panel.add(loginLabel, gbc);

            loginLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            
            loginLabel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    LoginPage.open_page(frame);
                }
            });

            frame.getRootPane().setDefaultButton(registerButton);
            frame.add(panel);
            frame.setVisible(true);
        }
    }
