
package cs.toronto.edu;


import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class MainPage {

    private static JFrame create_frame() {
        JFrame frame = new JFrame("StockSocialNetwork");
        frame.setSize(600, 400);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        return frame;
    }

    public static void open_page(int accountID) {
        SwingUtilities.invokeLater(() -> open_page(accountID, create_frame()));
    }

    public static void open_page(int accountID, JFrame frame) {
        frame.setTitle("StockSocialNetwork");
        frame.getContentPane().removeAll();
        frame.repaint();

        JLabel label = new JLabel(
            "Hello ".concat(DatabaseUtil.get_username(accountID, "User")),
            SwingConstants.CENTER
        );

        JButton portfoliosButton = new JButton("Portfolios");
        portfoliosButton.addActionListener(e -> PortfoliosPage.open_page(accountID, frame));

        JButton stockListButton = new JButton("Stock Lists");
        stockListButton.addActionListener(e -> StockListPage.open_page(accountID, frame));

        JButton friendsButton = new JButton("Friends");
        friendsButton.addActionListener(e -> FriendsPage.open_page(accountID, frame));

        JPanel navigation = new JPanel();
        navigation.setLayout(new GridLayout(3, 1, 0, 10));

        navigation.add(portfoliosButton);
        navigation.add(stockListButton);
        navigation.add(friendsButton);

        frame.add(label, BorderLayout.NORTH);
        frame.add(navigation);
        frame.setVisible(true);
    }
}
