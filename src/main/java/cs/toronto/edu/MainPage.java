
package cs.toronto.edu;


import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class MainPage {

    public static void mainPage(int accountID) {
        SwingUtilities.invokeLater(() -> {

            JFrame frame = new JFrame("StockSocialNetwork - Main Page");
            frame.setSize(600, 400);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);

            JLabel label = new JLabel(
                "Welcome! Your AccountID is: " + accountID,
                SwingConstants.CENTER
            );

            JButton friendsButton = new JButton("Friends");

            friendsButton.addActionListener(e-> {
                frame.dispose();
                FriendsPage.friendsPage(accountID);
            });

            JButton stockListButton = new JButton("Stock Lists");
            stockListButton.addActionListener(e->{
                frame.dispose();
                StockListPage.stockListPage(accountID);
            });

            frame.add(label,BorderLayout.NORTH);
            frame.add(stockListButton, BorderLayout.CENTER);
            frame.add(friendsButton, BorderLayout.SOUTH);
            frame.setVisible(true);
        });
    }
}
