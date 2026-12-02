
package cs.toronto.edu;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class StockListPage {

    public static void stockListPage(int accountID) {

        SwingUtilities.invokeLater(() -> {

            JFrame frame = new JFrame("StockSocialNetwork - Stock Lists");
            frame.setSize(700, 450);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setLayout(new BorderLayout());

            // Back to Menu button
            JButton backButton = new JButton("Back to Menu");

            backButton.addActionListener(e -> {
                frame.dispose();
                MainPage.mainPage(accountID);
            });

            // Create Stock List button
            JButton createButton = new JButton("Create Stock List");

            createButton.addActionListener(e -> {
                CreateStockListPage.createStockListPage(frame, accountID);
            });

            // Top panel
            JPanel topPanel = new JPanel(new BorderLayout());

            topPanel.add(backButton, BorderLayout.WEST);
            topPanel.add(createButton, BorderLayout.EAST);

            // Main content panel
            JPanel stockListsPanel = new JPanel(new BorderLayout());

            JLabel titleLabel = new JLabel(
                "Your Stock Lists", JLabel.CENTER
            );

            stockListsPanel.add(titleLabel, BorderLayout.NORTH);

            // Add panels to frame
            frame.add(topPanel, BorderLayout.NORTH);
            frame.add(stockListsPanel, BorderLayout.CENTER);

            frame.setVisible(true);
        });
    }
}
