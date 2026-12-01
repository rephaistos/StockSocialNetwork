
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

    public class RegisterPage {

        public static void main(String[] args) {

            SwingUtilities.invokeLater(() -> {

                JFrame frame = new JFrame("StockSocialNetwork - Register");
                frame.setSize(420, 360);
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setLocationRelativeTo(null);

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
                    char[] password = passwordField.getPassword();

                    if (email.isEmpty() || password.length == 0 || username.isEmpty()) {
                        JOptionPane.showMessageDialog(
                            frame,
                            "Please enter your email, password and username"
                        );
                        return;
                    }

                    if (!username.matches("[a-zA-Z]+")) {
                        JOptionPane.showMessageDialog(frame,
                            "Username can only contain letters.");
                        return;
                    }

                    AuthService authService = new AuthService();

                    try {
                        boolean success = authService.Register(email, new String(password), username);

                        if (success) {
                            JOptionPane.showMessageDialog(frame, "Register successful!");
                        }
                        else {
                            JOptionPane.showMessageDialog(frame,"Register unsuccessful!");
                        }

                    }
                    catch (SQLException ex) {
                        JOptionPane.showMessageDialog(frame,"Database error: " + ex.getMessage());
                    }
                    finally {
                        Arrays.fill(password, '\0');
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
                        frame.dispose();
                        LoginPage.main(new String[0]);
                    }
                });

                frame.getRootPane().setDefaultButton(registerButton);
                frame.add(panel);
                frame.setVisible(true);
            });
        }
    }
