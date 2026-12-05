package cs.toronto.edu;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

public class PortfoliosPage {

    private static JFrame frame;
    private static JPanel portfolios_list;

    // Map from symbols to dates and prices
    public static Map<String, List<Object[]>> new_prices_cache = new HashMap<>();

    // Map from portfolio id to cov and corr matrices
    public static Map<String, String[][]> cov_cache = new HashMap<>();
    public static Map<String, String[][]> corr_cache = new HashMap<>();

    // Call this function to go to the portfolios page
    public static void open_page(int account_id, JFrame frame) {
        
        PortfoliosPage.frame = frame;
        frame.setTitle("StockSocialNetwork - Portfolios");
        frame.getContentPane().removeAll();
        frame.repaint();
        
        // Top row of buttons:
        // Button to return to the main menu
        // Entry and Button to create a new portfolio with the entered name
        JButton backButton = new JButton("Home");
        backButton.addActionListener(e -> MainPage.open_page(account_id, frame));
        JTextField newPortfolioField = new JTextField(30);
        JButton newPortfolioButton = new JButton("Create Portfolio");
        newPortfolioButton.addActionListener(l -> create_portfolio(account_id, newPortfolioField.getText().trim()));

        // Top section
        JPanel header = new JPanel(new BorderLayout(0, 10));

        header.add(backButton, BorderLayout.WEST);
        header.add(newPortfolioField, BorderLayout.CENTER);
        header.add(newPortfolioButton, BorderLayout.EAST);

        // List of portfolios
        portfolios_list = new JPanel();
        portfolios_list.setLayout(new BoxLayout(portfolios_list, BoxLayout.Y_AXIS));

        update_portfolio_list(account_id);

        // Add panels to frame
        frame.add(header, BorderLayout.NORTH);
        frame.add(new JScrollPane(portfolios_list));

        frame.setVisible(true);
    }

    private static void create_portfolio(int account_id, String name) {
        String sql_insert = "INSERT INTO portfolio (cash, name, accountid) VALUES (?, ?, ?) RETURNING portfolioid;";

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "You must enter a name for your portfolio");
            return;
        }

        try (Connection connection = DatabaseUtil.connect()) {

            try (PreparedStatement statement = connection.prepareStatement(sql_insert)) {
                statement.setInt(1, 0);
                statement.setString(2, name);
                statement.setInt(3, account_id);
            
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        int portfolio_id = rs.getInt("portfolioid");
                        JOptionPane.showMessageDialog(frame, "New portfolio \"" + name + "\" created");
                        PortfolioPage.open_page(account_id, portfolio_id);
                        return;
                    }
                }
            }

        }
        catch (SQLException ex) {
            System.err.print(ex);
        }

        JOptionPane.showMessageDialog(frame, "Unable to create portfolio");
    }

    private static void delete_portfolio(int portfolio_id) {
        String sql_search = "SELECT shares FROM inportfolio WHERE portfolioid = ?;";
        String sql_delete = "DELETE FROM portfolio WHERE portfolioid = ?;";

        try (Connection connection = DatabaseUtil.connect()) {
        
            try (PreparedStatement statement = connection.prepareStatement(sql_search)) {
                statement.setInt(1, portfolio_id);
            
                ResultSet rs = statement.executeQuery();

                while (rs.next()) {
                    if (rs.getInt("shares") != 0) {
                        JOptionPane.showMessageDialog(frame, "Cannot delete a portfolio with owned shares.");
                        return;
                    }
                }
            }

            try (PreparedStatement statement = connection.prepareStatement(sql_delete)) {
                statement.setInt(1, portfolio_id);
            
                statement.executeUpdate();
                
                return;
            }

        }
        catch (SQLException ex) {
            System.err.print(ex);
        }

        JOptionPane.showMessageDialog(frame, "Unable to delete portfolio");
    }

    private static void rename_portfolio(String new_name, int portfolio_id) {
        String sql_rename = "UPDATE portfolio SET name = ? WHERE portfolioid = ?;";

        try (Connection connection = DatabaseUtil.connect()) {

            try (PreparedStatement statement = connection.prepareStatement(sql_rename)){
                statement.setString(1, new_name);
                statement.setInt(2, portfolio_id);
            
                statement.executeUpdate();
                
                return;
            }

        }
        catch (SQLException ex) {
            System.err.print(ex);
        }

        JOptionPane.showMessageDialog(frame, "Unable to update portfolio");
    }

    public static void update_portfolio_list(int account_id) {
        String sql_select = "SELECT name, portfolioid FROM portfolio WHERE accountid = ?;";

        try (Connection connection = DatabaseUtil.connect()) {

            try (PreparedStatement statement = connection.prepareStatement(sql_select)){
                statement.setInt(1, account_id);

                try (ResultSet rs = statement.executeQuery()) {
                    portfolios_list.removeAll();
                    
                    while (rs.next()) {
                        JPanel row = new JPanel(new BorderLayout());
                        
                        String name = rs.getString("name");
                        int portfolio_id = rs.getInt("portfolioid");

                        float market_value = PortfolioPage.get_portfolio_market_value(portfolio_id);
        
                        JLabel name_label = new JLabel(name);
                        JLabel cash_label = new JLabel("Market Value: $%.2f".formatted(market_value), JLabel.CENTER);
                        
                        JButton edit_button = new JButton("Edit");
                        JButton open_button = new JButton("Open");
                        
                        JPanel actions_panel = new JPanel(new GridLayout(1, 2, 5, 0));
                        
                        actions_panel.add(edit_button);
                        actions_panel.add(open_button);
                        
                        row.add(name_label, BorderLayout.WEST);
                        row.add(cash_label, BorderLayout.CENTER);
                        row.add(actions_panel, BorderLayout.EAST);
                        
                        edit_button.addActionListener(l -> edit_portfolio(account_id, portfolio_id));
                        open_button.addActionListener(l -> PortfolioPage.open_page(account_id, portfolio_id));
                        
                        row.setBorder(BorderFactory.createRaisedBevelBorder());
                        
                        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
                        portfolios_list.add(row);
                    }

                    portfolios_list.revalidate();
                    portfolios_list.repaint();

                    return;
                }

            }

        }
        catch (SQLException ex) {
            System.err.print(ex);
        }

        JOptionPane.showMessageDialog(frame, "Unable to update portfolio list");
    }

    private static JDialog new_dialog(String name) {
        JDialog dialog = new JDialog(frame, name, true);
        dialog.setSize(300, 240);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLocationRelativeTo(frame);
        dialog.setLayout(new BorderLayout(30, 30));

        return dialog;
    }

    public static void edit_portfolio(int account_id, int portfolio_id) {
        JDialog dialog = new_dialog("Edit " + DatabaseUtil.get_portfolio_name(portfolio_id, "Portfolio"));
        
        JTextField name_field = new JTextField(30);
        name_field.setText(DatabaseUtil.get_portfolio_name(portfolio_id, "My Portfolio"));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));

        JButton cancel_button = new JButton("Cancel");
        cancel_button.addActionListener(l -> dialog.dispose());
        
        JButton save_button = new JButton("Save");
        save_button.addActionListener(l -> {
            click_rename_portfolio(name_field.getText().trim(), account_id, portfolio_id);
            dialog.dispose();
        });

        JButton delete_button = new JButton("Delete Portfolio");
        delete_button.addActionListener(l -> {
            click_delete_portfolio(account_id, portfolio_id);
            dialog.dispose();
        });

        dialog.add(name_field, BorderLayout.NORTH);
        buttons.add(cancel_button);
        buttons.add(save_button);
        dialog.add(buttons, BorderLayout.CENTER);
        dialog.add(delete_button, BorderLayout.SOUTH);

        dialog.getRootPane().setBorder(
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        dialog.setVisible(true);
    }

    public static void click_rename_portfolio(String new_name, int account_id, int portfolio_id) {
        if (new_name.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Portfolio name cannot be empty");
            return;
        }

        rename_portfolio(new_name, portfolio_id);
        update_portfolio_list(account_id);
    }

    public static void click_delete_portfolio(int account_id, int portfolio_id) {
        delete_portfolio(portfolio_id);
        update_portfolio_list(account_id);
    }
    

    // Subpage for a specific portfolio
    public class PortfolioPage {

        private static String portfolio_name = "";
        private static CardLayout card_layout;
        private static JPanel cards;
        private static JButton stocks_button;
        private static JPanel history_list;

        private static JLabel holdings_label;


        public static void open_page(int account_id, int portfolio_id) {
            
            portfolio_name = DatabaseUtil.get_portfolio_name(portfolio_id, "My Portfolio");

            frame.setTitle("StockSocialNetwork - " + portfolio_name);
            frame.getContentPane().removeAll();
            frame.repaint();
            
            // Button to return to the main menu
            JButton backButton = new JButton("Back");
            backButton.addActionListener(e -> PortfoliosPage.open_page(account_id, frame));
            JLabel portfolio_label = new JLabel(portfolio_name);
            portfolio_label.setHorizontalAlignment(SwingConstants.CENTER);
            holdings_label = new JLabel();
            update_portfolio_market_value(portfolio_id);
            holdings_label.setHorizontalAlignment(SwingConstants.CENTER);

            stocks_button = new JButton("Stock Holdings");
            JButton history_button = new JButton("Transaction History");
            JButton stats_button = new JButton("Portfolio Statistics");

            JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 10, 0));

            buttonPanel.add(stocks_button);
            buttonPanel.add(history_button);
            buttonPanel.add(stats_button);

            JPanel stocks_panel = new JPanel();
            stocks_panel.setLayout(new BoxLayout(stocks_panel, BoxLayout.Y_AXIS));

            JPanel portfolio_history = new JPanel();
            portfolio_history.setLayout(new BoxLayout(portfolio_history, BoxLayout.Y_AXIS));

            JPanel portfolio_stats = new JPanel();
            portfolio_stats.setLayout(new BoxLayout(portfolio_stats, BoxLayout.Y_AXIS));
        
            card_layout = new CardLayout();
            cards = new JPanel(card_layout);

            cards.add(new JScrollPane(stocks_panel), "stocks");
            cards.add(new JScrollPane(portfolio_history), "history");
            cards.add(new JScrollPane(portfolio_stats), "stats");

            stocks_button.addActionListener(l -> open_stocks(stocks_panel, account_id, portfolio_id));
            history_button.addActionListener(l -> open_history(portfolio_history, portfolio_id));
            stats_button.addActionListener(l -> open_statistics(portfolio_stats, portfolio_id));

            // Top section
            JPanel header = new JPanel(new BorderLayout(10, 0));
            header.add(backButton, BorderLayout.WEST);
            header.add(portfolio_label, BorderLayout.CENTER);
            header.add(holdings_label, BorderLayout.EAST);
            JPanel top_panel = new JPanel(new BorderLayout(0, 10));
            top_panel.add(header, BorderLayout.NORTH);
            top_panel.add(buttonPanel, BorderLayout.SOUTH);
            frame.add(top_panel, BorderLayout.NORTH);
            frame.add(cards, BorderLayout.CENTER);

            frame.setVisible(true);
            open_stocks(stocks_panel, account_id, portfolio_id);
        }

        private static void update_portfolio_market_value(int portfolio_id) {
            float market_value = get_portfolio_market_value(portfolio_id);
            holdings_label.setText("Market Value: $%.2f".formatted(market_value));
        }

        private static void open_stocks(JPanel panel, int account_id, int portfolio_id) {
            card_layout.show(cards, "stocks");
            panel.removeAll();

            float cash = DatabaseUtil.get_portfolio_cash(portfolio_id);
            
            // Cash holdings and options
            //  - current cash
            //  - entry to enter share amount
            //  - button to withdraw
            //  - button to deposit

            JPanel cash_panel = new JPanel();
            cash_panel.setLayout(new BoxLayout(cash_panel, BoxLayout.Y_AXIS));

            JPanel cash_buttons_panel = new JPanel();
            cash_buttons_panel.setLayout(new BoxLayout(cash_buttons_panel, BoxLayout.X_AXIS));

            JPanel cash_label = new JPanel();
            cash_label.add(new JLabel("Cash: $%.2f".formatted(cash)));

            JTextField cash_entry = new JTextField(10);
            cash_entry.setMaximumSize(new Dimension(cash_entry.getPreferredSize().width, 30));
            JButton deposit_button = new JButton("Deposit");
            JButton withdraw_button = new JButton("Withdraw");

            deposit_button.addActionListener(l -> {
                try {
                    deposit_cash(portfolio_id, Float.parseFloat(cash_entry.getText().trim()));
                    open_stocks(panel, account_id, portfolio_id);
                }
                catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(frame, "Enter a number");
                }
            });
            withdraw_button.addActionListener(l -> {
                try {
                    withdraw_cash(portfolio_id, Float.parseFloat(cash_entry.getText().trim()));
                    open_stocks(panel, account_id, portfolio_id);
                }
                catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(frame, "Enter a number");
                }
            });

            update_portfolio_market_value(portfolio_id);

            cash_panel.add(cash_entry);
            cash_buttons_panel.add(deposit_button);
            cash_buttons_panel.add(withdraw_button);
            cash_panel.add(cash_buttons_panel);


            // Adding a new stock
            //  - entry for the symbol
            //  - button to add to the list with 0 holdings

            JPanel add_stock_panel = new JPanel(new GridLayout(2, 1, 10, 10));
            // add_stock_panel.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));

            JTextField add_stock_entry = new JTextField(10);
            add_stock_entry.setMaximumSize(new Dimension(add_stock_entry.getPreferredSize().width, 30));
            JButton add_stock = new JButton("Add Stock");

            add_stock.addActionListener(l -> {
                add_stock(portfolio_id, add_stock_entry.getText().trim());
                open_stocks(panel, account_id, portfolio_id);
            });

            add_stock_panel.add(add_stock_entry);
            add_stock_panel.add(add_stock);

            // Stocks table
            // - symbol, shares, current value, total holdings

            String[] columns = {"Symbol", "Shares", "Holdings", "Market Value"};

            DefaultTableModel stocks_model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            JPanel stock_list_panel = new JPanel();
            JTable stocks_list = new JTable(stocks_model);
            stocks_list.setRowHeight(28);

            for (Object[] holding : get_stock_holdings(portfolio_id)) {
                String symbol = (String)holding[0];
                int shares = (Integer)holding[1];
                float holdings = (Float)holding[2];
                float current_value = (Float)holding[3];

                stocks_model.addRow(new Object[]{symbol, shares + " shares", "%.2f".formatted(holdings), "%.2f".formatted(current_value)});
            }
            stock_list_panel.add(new JScrollPane(stocks_list));
            stock_list_panel.setPreferredSize(new Dimension(stock_list_panel.getPreferredSize().width, 200));

            // Stock options bar
            //  - remove selected stock
            //  - open selected stock
            //  - refresh stocks

            JPanel stock_action_row = new JPanel();
            stock_action_row.setLayout(new BoxLayout(stock_action_row, BoxLayout.X_AXIS));

            JButton remove_stock_button = new JButton("Remove Selected Stock");
            JButton open_stock_button = new JButton("Open Selected Stock");
            JButton refresh_button = new JButton("Refresh");

            remove_stock_button.addActionListener(l -> {
                int selected = stocks_list.getSelectedRow();
                if (selected == -1) return;
                remove_stock(portfolio_id, (String)stocks_model.getValueAt(selected, 0));
                open_stocks(panel, account_id, portfolio_id);
            });
            open_stock_button.addActionListener(l -> {
                int selected = stocks_list.getSelectedRow();
                if (selected == -1) return;
                StockPage.open_page(account_id, portfolio_id, ((String)stocks_model.getValueAt(selected, 0)).toUpperCase());
            });
            refresh_button.addActionListener(l -> open_stocks(panel, account_id, portfolio_id));

            stock_action_row.add(remove_stock_button);
            stock_action_row.add(open_stock_button);
            stock_action_row.add(refresh_button);


            JPanel left_panel = new JPanel();
            left_panel.setLayout(new BoxLayout(left_panel, BoxLayout.Y_AXIS));
            JPanel main_panel = new JPanel();
            main_panel.setLayout(new BoxLayout(main_panel, BoxLayout.X_AXIS));


            left_panel.add(Box.createVerticalStrut(10));
            left_panel.add(cash_label);
            left_panel.add(Box.createVerticalStrut(10));
            left_panel.add(cash_panel);
            left_panel.add(Box.createVerticalStrut(30));
            left_panel.add(add_stock_panel);
            left_panel.add(Box.createVerticalGlue());
            main_panel.add(left_panel);
            main_panel.add(stock_list_panel);
            panel.add(main_panel);
            panel.add(stock_action_row);

            frame.revalidate();
            frame.repaint();
        }

        private static void open_history(JPanel panel, int portfolio_id) {
            card_layout.show(cards, "history");
            panel.removeAll();

            history_list = new JPanel();
            history_list.setLayout(new BoxLayout(history_list, BoxLayout.Y_AXIS));

            update_history_list(portfolio_id);

            panel.add(history_list);
        }


        private static JSpinner start_date_entry;
        private static JSpinner end_date_entry;
        private static JPanel cov_matrix_panel;
        private static JPanel corr_matrix_panel;
        
        private static void open_statistics(JPanel panel, int portfolio_id) {
            card_layout.show(cards, "stats");
            panel.removeAll();

            start_date_entry = new JSpinner(new SpinnerDateModel());
            start_date_entry.setEditor(new JSpinner.DateEditor(start_date_entry, "yyyy-MM-dd"));
            start_date_entry.setValue(java.sql.Date.valueOf("2013-02-08"));

            end_date_entry = new JSpinner(new SpinnerDateModel());
            end_date_entry.setEditor(new JSpinner.DateEditor(end_date_entry, "yyyy-MM-dd"));
            end_date_entry.setValue(java.sql.Date.valueOf("2018-02-07"));

            JButton generate_button = new JButton("Generate");

            List<Object[]> holdings = get_stock_holdings(portfolio_id);
            String[] symbols = new String[holdings.size()];
            String[] columns = new String[holdings.size() + 1];
            columns[0] = "";
            for (int i = 0; i < holdings.size(); i++) {
                symbols[i] = (String)holdings.get(i)[0];
                columns[i + 1] = symbols[i];
            }

            cov_matrix_panel = new JPanel();
            update_cov_matrix(portfolio_id, symbols, columns);
            cov_matrix_panel.setPreferredSize(new Dimension(cov_matrix_panel.getPreferredSize().width, cov_matrix_panel.getMinimumSize().height));

            corr_matrix_panel = new JPanel();
            update_corr_matrix(portfolio_id, symbols, columns);
            corr_matrix_panel.setPreferredSize(new Dimension(corr_matrix_panel.getPreferredSize().width, corr_matrix_panel.getMinimumSize().height));

            generate_button.addActionListener(l -> {
                update_cov_matrix(portfolio_id, symbols, columns);
                update_corr_matrix(portfolio_id, symbols, columns);
                frame.revalidate();
                frame.repaint();
            });

            JPanel action_row = new JPanel(new GridLayout(1, 3, 10, 0));
            action_row.add(start_date_entry);
            action_row.add(end_date_entry);
            action_row.add(generate_button);

            JPanel cov_label = new JPanel(new BorderLayout());
            cov_label.setMaximumSize(new Dimension(cov_label.getMaximumSize().width, cov_label.getMinimumSize().height));
            cov_label.add(new JLabel("COV Matrix"));

            JPanel corr_label = new JPanel(new BorderLayout());
            corr_label.setMaximumSize(new Dimension(corr_label.getMaximumSize().width, corr_label.getMinimumSize().height));
            corr_label.add(new JLabel("Correlation Matrix"));

            panel.add(action_row);
            panel.add(cov_label);
            panel.add(cov_matrix_panel);
            panel.add(corr_label);
            panel.add(corr_matrix_panel);
        }

        private static void update_cov_matrix(int portfolio_id, String[] symbols, String[] columns) {
            DefaultTableModel cov_matrix_model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            JTable cov_matrix_table = new JTable(cov_matrix_model);

            String[][] cov_matrix = cache_cov_matrix(portfolio_id, symbols,
                new java.sql.Date(((java.util.Date)start_date_entry.getValue()).getTime()),
                new java.sql.Date(((java.util.Date)end_date_entry.getValue()).getTime())
            );

            for (String[] cov_row : cov_matrix) {
                cov_matrix_model.addRow(cov_row);
            }
            cov_matrix_panel.removeAll();
            cov_matrix_panel.add(new JScrollPane(cov_matrix_table));
        }

        private static void update_corr_matrix(int portfolio_id, String[] symbols, String[] columns) {
            DefaultTableModel corr_matrix_model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            JTable corr_matrix_table = new JTable(corr_matrix_model);

            String[][] corr_matrix = cache_corr_matrix(portfolio_id, symbols,
                new java.sql.Date(((java.util.Date)start_date_entry.getValue()).getTime()),
                new java.sql.Date(((java.util.Date)end_date_entry.getValue()).getTime())
            );

            for (String[] corr_row : corr_matrix) {
                corr_matrix_model.addRow(corr_row);
            }
            corr_matrix_panel.removeAll();
            corr_matrix_panel.add(new JScrollPane(corr_matrix_table));
        }

        private static String[][] cache_cov_matrix(int portfolio_id, String[] symbols, Date start, Date end) {
            String key = "" + portfolio_id + "," + start.toString() + "," + end.toString();
            if (cov_cache.containsKey(key)) return cov_cache.get(key);

            String[][] cov_matrix = get_cov_matrix(portfolio_id, symbols, start, end);
            cov_cache.put(key, cov_matrix);
            return cov_matrix;
        }

        private static String[][] cache_corr_matrix(int portfolio_id, String[] symbols, Date start, Date end) {
            String key = "" + portfolio_id + "," + start.toString() + "," + end.toString();
            if (corr_cache.containsKey(key)) return corr_cache.get(key);

            String[][] corr_matrix = get_corr_matrix(portfolio_id, symbols, start, end);
            corr_cache.put(key, corr_matrix);
            return corr_matrix;
        }

        private static String[][] get_cov_matrix(int portfolio_id, String[] symbols, Date start, Date end) {
            String get_cov_matrix = """
            SELECT a.symbol AS symbol1, b.symbol AS symbol2, COVAR_SAMP(a.close, b.close) AS cov
            FROM stockhistory a JOIN stockhistory b ON a.date = b.date
            WHERE a.symbol IN (SELECT symbol FROM inportfolio WHERE portfolioid = ?)
            AND b.symbol IN (SELECT symbol FROM inportfolio WHERE portfolioid = ?)
            AND a.date BETWEEN ? AND ?
            GROUP BY a.symbol, b.symbol
            ORDER BY a.symbol, b.symbol;
            """;

            String[][] COV = new String[symbols.length][symbols.length + 1];

            if (start.after(end)) {
                JOptionPane.showMessageDialog(frame, "Invalid date range");
                return COV;
            }

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement cov_stmt = connection.prepareStatement(get_cov_matrix)) {
                    cov_stmt.setInt(1, portfolio_id);
                    cov_stmt.setInt(2, portfolio_id);
                    cov_stmt.setDate(3, start);
                    cov_stmt.setDate(4, end);

                    ResultSet rs = cov_stmt.executeQuery();

                    while (rs.next()) {
                        int i = Arrays.asList(symbols).indexOf(rs.getString("symbol1"));
                        int j = Arrays.asList(symbols).indexOf(rs.getString("symbol2"));
                        if (i < 0 || j < 0) continue;

                        double cov = rs.getDouble("cov");
                        COV[i][j+1] = rs.wasNull() ? "N/A" : "%.2f".formatted(cov);
                    }
                    for (int i = 0; i < symbols.length; i++) {
                        COV[i][0] = symbols[i];
                    }

                    return COV;
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to create COV matrix");
            return COV;
        }

        private static String[][] get_corr_matrix(int portfolio_id, String[] symbols, Date start, Date end) {
            String get_corr_matrix = """
            SELECT a.symbol AS symbol1, b.symbol AS symbol2, CORR(a.close, b.close) AS corr
            FROM stockhistory a JOIN stockhistory b ON a.date = b.date
            WHERE a.symbol IN (SELECT symbol FROM inportfolio WHERE portfolioid = ?)
            AND b.symbol IN (SELECT symbol FROM inportfolio WHERE portfolioid = ?)
            AND a.date BETWEEN ? AND ?
            GROUP BY a.symbol, b.symbol
            ORDER BY a.symbol, b.symbol;
            """;

            String[][] CORR = new String[symbols.length][symbols.length + 1];

            if (start.after(end)) {
                JOptionPane.showMessageDialog(frame, "Invalid date range");
                return CORR;
            }

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement corr_stmt = connection.prepareStatement(get_corr_matrix)) {
                    corr_stmt.setInt(1, portfolio_id);
                    corr_stmt.setInt(2, portfolio_id);
                    corr_stmt.setDate(3, start);
                    corr_stmt.setDate(4, end);

                    ResultSet rs = corr_stmt.executeQuery();

                    while (rs.next()) {
                        int i = Arrays.asList(symbols).indexOf(rs.getString("symbol1"));
                        int j = Arrays.asList(symbols).indexOf(rs.getString("symbol2"));
                        if (i < 0 || j < 0) continue;

                        double corr = rs.getDouble("corr");
                        CORR[i][j+1] = rs.wasNull() ? "N/A" : "%.2f".formatted(corr);
                    }
                    for (int i = 0; i < symbols.length; i++) {
                        CORR[i][0] = symbols[i];
                    }

                    return CORR;
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to create correlation matrix");
            return CORR;
        }

        private static void deposit_cash(int portfolio_id, float cash_value) {
            String sql_update = "UPDATE portfolio SET cash = ? WHERE portfolioid = ?;";
            
            float cash = DatabaseUtil.get_portfolio_cash(portfolio_id);

            if (cash_value <= 0) {
                JOptionPane.showMessageDialog(frame, "Enter a positive number");
                return;
            }

            if (cash_value >= 1000000) {
                JOptionPane.showMessageDialog(frame, "Too large of a number");
                return;
            }

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement statement = connection.prepareStatement(sql_update)) {
                    statement.setFloat(1, cash + cash_value);
                    statement.setInt(2, portfolio_id);
                
                    statement.executeUpdate();

                    JOptionPane.showMessageDialog(frame, "Deposited $%.2f".formatted(cash_value));
                    
                    return;
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to deposit cash");
        }

        private static void withdraw_cash(int portfolio_id, float cash_value) {
            String sql_update = "UPDATE portfolio SET cash = ? WHERE portfolioid = ?;";

            float cash = DatabaseUtil.get_portfolio_cash(portfolio_id);

            if (cash < cash_value) {
                JOptionPane.showMessageDialog(frame, "Insufficient funds");
                return;
            }

            if (cash_value <= 0) {
                JOptionPane.showMessageDialog(frame, "Enter a positive number");
                return;
            }

            if (cash_value >= 1000000) {
                JOptionPane.showMessageDialog(frame, "Too large of a number");
                return;
            }

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement statement = connection.prepareStatement(sql_update)){
                    statement.setFloat(1, cash - cash_value);
                    statement.setInt(2, portfolio_id);
                
                    statement.executeUpdate();

                    JOptionPane.showMessageDialog(frame, "Withdrew $%.2f".formatted(cash_value));
                    
                    return;
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to withdraw cash");
        }

        // Return a list of the portfolio's stocks' (symbol, shares, current holdings, and close price)
        private static List<Object[]> get_stock_holdings(int portfolio_id) {
            String sql_select = "SELECT DISTINCT ON (symbol) symbol, shares, close, shares * close as holdings "
                              + "FROM inportfolio NATURAL JOIN stockhistory "
                              + "WHERE portfolioid = ? "
                              + "ORDER BY symbol, date DESC;";

            List<Object[]> holdings = new ArrayList<>();

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement statement = connection.prepareStatement(sql_select)){
                    statement.setInt(1, portfolio_id);
                
                    ResultSet rs = statement.executeQuery();
                    while (rs.next()) {
                        Object[] row = new Object[]{
                            rs.getString("symbol"),
                            rs.getInt("shares"),
                            rs.getFloat("holdings"),
                            rs.getFloat("close")
                        };
                        if (new_prices_cache.containsKey((String)row[0])) {
                            row[3] = new_prices_cache.get((String)row[0]).getLast()[1];
                            row[2] = (Integer)row[1] * (Float)row[3];
                        }
                        holdings.add(row);
                    }
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }
            return holdings;
        }

        private static float get_portfolio_market_value(int portfolio_id) {
            String sql_select = "SELECT DISTINCT ON (symbol) symbol, shares, close "
                              + "FROM inportfolio NATURAL JOIN stockhistory "
                              + "WHERE portfolioid = ? "
                              + "ORDER BY symbol, date DESC;";


            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement statement = connection.prepareStatement(sql_select)){
                    statement.setInt(1, portfolio_id);
                
                    ResultSet rs = statement.executeQuery();
                    float total = DatabaseUtil.get_portfolio_cash(portfolio_id);
                    while (rs.next()) {
                        String symbol = rs.getString("symbol");
                        int shares = rs.getInt("shares");
                        float close = rs.getFloat("close");
                        if (new_prices_cache.containsKey(symbol)) close = (Float)new_prices_cache.get(symbol).getLast()[1];
                        total += shares * close;
                    }
                    return total;
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }
            return 0;
        }

        private static void add_stock(int portfolio_id, String symbol) {
            String sql_select = "SELECT symbol FROM stocks WHERE symbol = ?;";
            String sql_insert = "INSERT INTO inportfolio (portfolioid, symbol, shares) VALUES (?, ?, ?);";

            symbol = symbol.toUpperCase();

            try (Connection connection = DatabaseUtil.connect()) {

                // Verify stock exists
                try (PreparedStatement statement = connection.prepareStatement(sql_select)){
                    statement.setString(1, symbol);
                
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            JOptionPane.showMessageDialog(frame, "Unknown symbol");
                            return;
                        }
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(sql_insert)){
                    statement.setInt(1, portfolio_id);
                    statement.setString(2, symbol);
                    statement.setInt(3, 0);
                
                    statement.executeUpdate();

                    cov_cache.clear();
                    corr_cache.clear();
                    
                    return;
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to add stock");
        }

        private static void remove_stock(int portfolio_id, String symbol) {
            String sql_search = "SELECT shares FROM inportfolio WHERE portfolioid = ? AND symbol = ?;";
            String sql_delete = "DELETE FROM inportfolio WHERE portfolioid = ? AND symbol = ?;";

            symbol = symbol.toUpperCase();

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement statement = connection.prepareStatement(sql_search)){
                    statement.setInt(1, portfolio_id);
                    statement.setString(2, symbol);
                
                    ResultSet rs = statement.executeQuery();

                    if (!rs.next()) return;

                    if (rs.getInt("shares") != 0) {
                        JOptionPane.showMessageDialog(frame, "Cannot remove a stock with owned shares.");
                        return;
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(sql_delete)){
                    statement.setInt(1, portfolio_id);
                    statement.setString(2, symbol);
                
                    statement.executeUpdate();

                    cov_cache.clear();
                    corr_cache.clear();
                    
                    return;
                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to remove stock");
        }

        public static void update_history_list(int portfolio_id) {
            String sql_select = "SELECT symbol, shares, price, timestamp FROM transactions WHERE portfolioid = ? ORDER BY timestamp DESC;";

            DateTimeFormatter date_formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement statement = connection.prepareStatement(sql_select)) {
                    statement.setInt(1, portfolio_id);

                    try (ResultSet rs = statement.executeQuery()) {
                        history_list.removeAll();
                        
                        while (rs.next()) {
                            JPanel row = new JPanel(new GridLayout(1, 4, 10, 0));
                            
                            String symbol = rs.getString("symbol").toUpperCase();
                            int shares = rs.getInt("shares");
                            float price = rs.getFloat("price");
                            Timestamp timestamp = rs.getTimestamp("timestamp");
                            
                            JLabel symbol_label = new JLabel(symbol);
                            JLabel shares_label = new JLabel("%d shares".formatted(shares), JLabel.CENTER);
                            JLabel price_label = new JLabel("$%.2f".formatted(price), JLabel.CENTER);
                            JLabel timestamp_label = new JLabel(timestamp.toInstant().atZone(ZoneId.systemDefault()).format(date_formatter), JLabel.RIGHT);
                            
                            row.add(symbol_label);
                            row.add(shares_label);
                            row.add(price_label);
                            row.add(timestamp_label);
                            
                            row.setBorder(BorderFactory.createRaisedBevelBorder());
                            
                            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
                            history_list.add(row);
                        }

                        if (history_list.getComponentCount() == 0) {
                            history_list.add(new JLabel("You have not made any transactions yet."));
                        }

                        return;
                    }
                }
            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to update history list");
        }

    }

    public class StockPage {

        private static JPanel stock_info_bar;
        private static StockGraph stock_graph;

        public static void open_page(int account_id, int portfolio_id, String symbol) {

            frame.setTitle("StockSocialNetwork - " + symbol);
            frame.getContentPane().removeAll();

            JPanel header = new JPanel(new BorderLayout(10, 0));
            JPanel body = new JPanel();
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            JPanel footer = new JPanel(new BorderLayout(10, 0));
            
            JButton back_button = new JButton("Back");
            back_button.addActionListener(l -> PortfolioPage.open_page(account_id, portfolio_id));
            
            header.add(back_button, BorderLayout.WEST);
            header.add(new JLabel(symbol), BorderLayout.CENTER);

            // Display current shares, current holdings, current market value
            stock_info_bar = new JPanel(new GridLayout(1, 3, 10, 0));

            body.add(stock_info_bar);

            // Allow the user to sell/buy stocks
            JPanel transaction_panel = new JPanel(new GridLayout(1, 3, 10, 0));

            JTextField shares_entry = new JTextField(8);
            JButton buy_button = new JButton("Buy");
            JButton sell_button = new JButton("Sell");

            buy_button.addActionListener(l -> {
                try {
                    buy_stock(portfolio_id, symbol, Integer.parseInt(shares_entry.getText().trim()));
                    update_page(portfolio_id, symbol);
                }
                catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(frame, "Enter a number");
                }
            });
            sell_button.addActionListener(l -> {
                try {
                    sell_stock(portfolio_id, symbol, Integer.parseInt(shares_entry.getText().trim()));
                    update_page(portfolio_id, symbol);
                }
                catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(frame, "Enter a number");
                }
            });

            transaction_panel.add(shares_entry);
            transaction_panel.add(buy_button);
            transaction_panel.add(sell_button);

            body.add(transaction_panel);

            // Display a graph of the current data and new data combined
            // With a bar to change the range of time
            
            stock_graph = new StockGraph(symbol);

            body.add(stock_graph);

            JPanel stock_graph_buttons = new JPanel(new GridLayout(1, 4, 10, 0));

            JButton graph_all_button = new JButton("All");
            JButton graph_year_button = new JButton("Year");
            JButton graph_month_button = new JButton("Month");
            JButton graph_week_button = new JButton("Week");

            graph_all_button.addActionListener(l -> stock_graph.set_range("all"));
            graph_year_button.addActionListener(l -> stock_graph.set_range("year"));
            graph_month_button.addActionListener(l -> stock_graph.set_range("month"));
            graph_week_button.addActionListener(l -> stock_graph.set_range("week"));

            stock_graph_buttons.add(graph_all_button);
            stock_graph_buttons.add(graph_year_button);
            stock_graph_buttons.add(graph_month_button);
            stock_graph_buttons.add(graph_week_button);

            body.add(stock_graph_buttons);

            // Entry and button to add a new value to the data

            JButton toggle_predict_button = new JButton("Toggle Predicting");
            JTextField add_value_entry = new JTextField(10);
            JButton add_value_button = new JButton("Add Current Value");

            toggle_predict_button.addActionListener(l -> stock_graph.toggle_predicting());
            add_value_button.addActionListener(l -> {
                try {
                    add_stock_value(symbol, Float.parseFloat(add_value_entry.getText().trim()));
                    update_page(portfolio_id, symbol);
                }
                catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(frame, "Enter a number");
                }
            });

            footer.add(toggle_predict_button, BorderLayout.WEST);
            footer.add(add_value_entry, BorderLayout.CENTER);
            footer.add(add_value_button, BorderLayout.EAST);

            // Add panels to the screen

            update_page(portfolio_id, symbol);

            frame.add(header, BorderLayout.NORTH);
            frame.add(body, BorderLayout.CENTER);
            frame.add(footer, BorderLayout.SOUTH);

            frame.setVisible(true);
            frame.revalidate();
            frame.repaint();
        }

        public static void update_page(int portfolio_id, String symbol) {

            // Header

            Object[] stock_info = get_shares(portfolio_id, symbol);

            stock_info_bar.removeAll();
            stock_info_bar.add(new JLabel("Market Price: $%.2f".formatted(stock_info[0])));
            stock_info_bar.add(new JLabel("Shares: %d".formatted(stock_info[1])));
            stock_info_bar.add(new JLabel("Holdings: $%.2f".formatted(stock_info[2])));

            // Market
            stock_graph.update_data();

            frame.revalidate();
            frame.repaint();
        }

        public static void buy_stock(int portfolio_id, String symbol, int shares) {
            String sql_insert_inportfolio = "INSERT INTO inportfolio (portfolioid, symbol, shares) VALUES (?, ?, ?) ON CONFLICT (portfolioid, symbol) DO UPDATE SET shares = EXCLUDED.shares;";
            String sql_insert_transactions = "INSERT INTO transactions (timestamp, shares, price, portfolioid, symbol) VALUES (?, ?, ?, ?, ?);";
            String sql_update_portfolio = "UPDATE portfolio SET cash = ? WHERE portfolioid = ?;";

            if (shares <= 0) {
                JOptionPane.showMessageDialog(frame, "Enter a positive number");
                return;
            }

            float cash = DatabaseUtil.get_portfolio_cash(portfolio_id);

            try (Connection connection = DatabaseUtil.connect()) {
                try {
                    connection.setAutoCommit(false);

                    int owned_shares = (Integer)get_shares(portfolio_id, symbol)[1];
                    float market_price = get_current_price(symbol);

                    if (market_price == 0) {
                        JOptionPane.showMessageDialog(frame, "Unable to retrieve current price");
                        connection.rollback();
                        return;
                    }

                    if (market_price * shares > cash) {
                        JOptionPane.showMessageDialog(frame, "Not enough funds");
                        connection.rollback();
                        return;
                    }

                    try (PreparedStatement statement = connection.prepareStatement(sql_insert_inportfolio)) {
                        statement.setInt(1, portfolio_id);
                        statement.setString(2, symbol);
                        statement.setInt(3, owned_shares + shares);

                        statement.executeUpdate();
                    }

                    try (PreparedStatement statement = connection.prepareStatement(sql_insert_transactions)) {
                        statement.setTimestamp(1, new Timestamp(System.currentTimeMillis()));
                        statement.setInt(2, shares);
                        statement.setFloat(3, market_price);
                        statement.setInt(4, portfolio_id);
                        statement.setString(5, symbol);

                        statement.executeUpdate();
                    }

                    try (PreparedStatement statement = connection.prepareStatement(sql_update_portfolio)) {
                        statement.setFloat(1, cash - market_price * shares);
                        statement.setInt(2, portfolio_id);

                        statement.executeUpdate();
                    }

                    connection.commit();
                    return;
                }
                catch (SQLException ex) {
                    System.err.print(ex);
                    connection.rollback();
                }
            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to make purchase");
        }

        public static void sell_stock(int portfolio_id, String symbol, int shares) {
            String sql_insert_inportfolio = "INSERT INTO inportfolio (portfolioid, symbol, shares) VALUES (?, ?, ?) ON CONFLICT (portfolioid, symbol) DO UPDATE SET shares = EXCLUDED.shares;";
            String sql_insert_transactions = "INSERT INTO transactions (timestamp, shares, price, portfolioid, symbol) VALUES (?, ?, ?, ?, ?);";
            String sql_update_portfolio = "UPDATE portfolio SET cash = ? WHERE portfolioid = ?;";

            if (shares <= 0) {
                JOptionPane.showMessageDialog(frame, "Enter a positive number");
                return;
            }

            float cash = DatabaseUtil.get_portfolio_cash(portfolio_id);

            try (Connection connection = DatabaseUtil.connect()) {
                try {
                    connection.setAutoCommit(false);

                    int owned_shares = (Integer)get_shares(portfolio_id, symbol)[1];
                    float market_price = get_current_price(symbol);
                    
                    if (owned_shares < shares) {
                        JOptionPane.showMessageDialog(frame, "Missing shares");
                        connection.rollback();
                        return;
                    }

                    try (PreparedStatement statement = connection.prepareStatement(sql_insert_inportfolio)) {
                        statement.setInt(1, portfolio_id);
                        statement.setString(2, symbol);
                        statement.setInt(3, owned_shares - shares);

                        statement.executeUpdate();
                    }

                    try (PreparedStatement statement = connection.prepareStatement(sql_insert_transactions)) {
                        statement.setTimestamp(1, new Timestamp(System.currentTimeMillis()));
                        statement.setInt(2, -shares);
                        statement.setFloat(3, market_price);
                        statement.setInt(4, portfolio_id);
                        statement.setString(5, symbol);

                        statement.executeUpdate();
                    }

                    try (PreparedStatement statement = connection.prepareStatement(sql_update_portfolio)) {
                        statement.setFloat(1, cash + market_price * shares);
                        statement.setInt(2, portfolio_id);

                        statement.executeUpdate();
                    }

                    connection.commit();
                    return;
                }
                catch (SQLException ex) {
                    System.err.print(ex);
                    connection.rollback();
                }
            }
            catch (SQLException ex) {
                System.err.print(ex);
            }

            JOptionPane.showMessageDialog(frame, "Unable to sell");
        }

        public static float get_current_price(String symbol) throws SQLException {
            String sql_select = "SELECT DISTINCT ON (date) close FROM stockhistory WHERE symbol = ? ORDER BY date DESC;";

            if (new_prices_cache.containsKey(symbol)) return (Float)new_prices_cache.get(symbol).getLast()[1];

            try (Connection connection = DatabaseUtil.connect()) {
                try(PreparedStatement statement = connection.prepareStatement(sql_select)) {
                    statement.setString(1, symbol);
                    ResultSet rs = statement.executeQuery();
                    if (rs.next()) return rs.getFloat("close");
                }
            }
            return 0;
        }

        // Get basic information about a speciific stock in a protfolio (market value, shares, holdings)
        public static Object[] get_shares(int portfolio_id, String symbol) {
            String sql_select = "SELECT DISTINCT ON (date) close, shares, shares * close as holdings "
                              + "FROM inportfolio NATURAL JOIN stockhistory "
                              + "WHERE portfolioid = ? AND symbol = ? "
                              + "ORDER BY date DESC;";

            try (Connection connection = DatabaseUtil.connect()) {

                try (PreparedStatement statement = connection.prepareStatement(sql_select)) {
                    statement.setInt(1, portfolio_id);
                    statement.setString(2, symbol);
                
                    ResultSet rs = statement.executeQuery();
                    if (rs.next()) {
                        
                        Object[] row = new Object[]{
                            rs.getFloat("close"),
                            rs.getInt("shares"),
                            rs.getFloat("holdings")
                        };
                        if (new_prices_cache.containsKey(symbol)) {
                            row[0] = new_prices_cache.get(symbol).getLast()[1];
                            row[2] = (Float)row[0] * (Integer)row[1];
                        }
                        return row;
                    }

                }

            }
            catch (SQLException ex) {
                System.err.print(ex);
            }
            return new Object[]{0f, 0, 0f};
        }

        public static void add_stock_value(String symbol, float current_value) {
            if (current_value <= 0) {
                JOptionPane.showMessageDialog(frame, "Enter a positive number");
                return;
            }
            Object[] cache = new Object[]{new Date(System.currentTimeMillis()), current_value};
            if (new_prices_cache.containsKey(symbol)) {
                new_prices_cache.get(symbol).add(cache);
                return;
            }
            new_prices_cache.put(symbol, new ArrayList<>(){{add(cache);}});
        }

        private static class StockGraph extends JPanel {
            private final List<LocalDate> dates = new ArrayList<>();
            private final List<Float> values = new ArrayList<>();

            String symbol;
            String view_range = "all";

            public Boolean predicting = false;

            public StockGraph(String symbol) {
                this.symbol = symbol.toUpperCase();
                setPreferredSize(new Dimension(650, 300));
            }

            // Either "all", "year", "month", or "week"
            public void set_range(String range) {
                view_range = range;
                repaint();
            }

            public void toggle_predicting() {
                predicting = !predicting;
                repaint();
            }

            public void update_data() {
                String sql_select = "SELECT date, close FROM stockhistory WHERE symbol = ? ORDER BY date;";
                
                dates.clear();
                values.clear();

                try (Connection connection = DatabaseUtil.connect()) {

                    try (PreparedStatement statement = connection.prepareStatement(sql_select)) {
                        statement.setString(1, symbol);
                    
                        ResultSet rs = statement.executeQuery();
                        while (rs.next()) {
                            dates.add(rs.getDate("date").toLocalDate());
                            values.add(rs.getFloat("close"));
                        }
                        if (new_prices_cache.containsKey(symbol)) {
                            for (Object[] date_value : new_prices_cache.get(symbol)) {
                                dates.add(((Date)date_value[0]).toLocalDate());
                                values.add((Float)date_value[1]);
                            }
                        }

                    }

                }
                catch (SQLException ex) {
                    System.err.print(ex);
                }

                repaint();
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D)graphics.create();
                try {
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    int left = 75, top = 30, right = getWidth() - 30, bottom = getHeight() - 40;
                    
                    if (right <= left || bottom <= top) return;
                    
                    if (values.isEmpty()) {
                        g.drawString("No price data available", left, top + 20);
                        return;
                    }
                    
                    double min = java.util.Collections.min(values), max = java.util.Collections.max(values);

                    int left_ind = 0;
                    int right_ind = dates.size() - 1;
                    switch (view_range) {
                        case "year" -> {
                            left_ind = Collections.binarySearch(dates, dates.get(right_ind).minusYears(1));
                        }
                        case "month" -> {
                            left_ind = Collections.binarySearch(dates, dates.get(right_ind).minusMonths(1));
                        }
                        case "week" -> {
                            left_ind = Collections.binarySearch(dates, dates.get(right_ind).minusWeeks(1));
                        }
                    }
                    if (left_ind < 0) left_ind = -left_ind - 1;
                    
                    if (min == max) {
                        min -= 1;
                        max += 1;
                    }

                    int pred_y = 0;
                    if (predicting) {

                        // Prediction could be much better than this (linear regression, polynomial regression, etc)
                        // But this is the functionality which is the only focus of the project specifications
                        int range_left = left_ind + (values.size() - left_ind) * 2 / 3;
                        int range_right = values.size() - 1;
                        float sum = 0;
                        for (float value : values.subList(range_left, range_right)) {
                            sum += value;
                        }

                        // The prediction is the average of the previous forth of the datapoints + a third of the increase over the last half of the data
                        pred_y = (int)(sum / (Math.max(1, range_right - range_left))) + (int)(values.get(range_right) - values.get(range_left));

                        if (pred_y > max) max = pred_y;
                        else if (pred_y < min) min = pred_y;
                    }
                    
                    for (int i = 0; i <= 4; i++) {
                        int y = bottom - (bottom - top) * i / 4;
                        
                        g.setColor(Color.LIGHT_GRAY);
                        g.drawLine(left, y, right, y);
                        g.setColor(getForeground());
                        g.drawString("$%.2f".formatted(min + (max - min) * i / 4), 5, y);
                    }
                    
                    long first = dates.get(left_ind).toEpochDay();
                    long last = dates.get(right_ind).toEpochDay();
                    
                    int far_right = right;
                    if (predicting) {
                        right = (int)(right * 0.75);
                    }
                    
                    g.drawString(dates.get(left_ind).toString(), left, bottom + 20);
                    if (last != first) g.drawString(dates.get(right_ind).toString(), right - 75, bottom + 20);
                    
                    g.setColor(new Color(40, 130, 190));
                    
                    int old_x = 0, old_y = 0;
                    for (int i = left_ind; i <= right_ind; i++) {
                        int x = left + (int)((right - left) * (dates.get(i).toEpochDay() - first) / (double)Math.max(1, last - first));
                        int y = bottom - (int)((bottom - top) * (values.get(i) - min) / (max - min));
                        if (i > left_ind) g.drawLine(old_x, old_y, x, y);
                        old_x = x; old_y = y;
                    }

                    if (predicting) {

                        int y = bottom - (int)((bottom - top) * (pred_y - min) / (max - min));

                        g.setColor(new Color(140, 150, 90));
                        g.drawLine(old_x, old_y, far_right, y);

                        LocalDate predicted_date = dates.get(right_ind).plusDays(ChronoUnit.DAYS.between(dates.get(left_ind), dates.get(right_ind)) / 3);
                        g.drawString(predicted_date.toString(), far_right - 75, bottom + 20);
                    }
                }
                finally {
                    g.dispose();
                }
            }

        }
    
    }

}
