import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

public class InventoryApp extends JFrame {

    private static final InventoryEngine engine = new InventoryEngine();
    private int skuCounter = 301;

    // =========================================================================
    // ONLINE SHOP COLOR PALETTE (PAREHONG-PAREHO SA LOGIN PANEL)
    // =========================================================================
    private static final Color PRIMARY_ORANGE_DARK  = new Color(198, 67, 35);
    private static final Color PRIMARY_ORANGE_LIGHT = new Color(238, 77, 45);
    private static final Color HOVER_ORANGE         = new Color(215, 58, 28);
    private static final Color SOFT_ORANGE          = new Color(255, 244, 240);
    private static final Color BG_LIGHT             = new Color(244, 246, 249);
    private static final Color CARD_WHITE           = Color.WHITE;
    private static final Color INPUT_BG             = new Color(248, 249, 250);
    private static final Color BORDER_GRAY          = new Color(218, 222, 228);
    private static final Color TEXT_DARK            = new Color(34, 34, 34);
    private static final Color TEXT_MUTED           = new Color(115, 115, 115);

    private static final Color GREEN_ACTION         = new Color(22, 163, 74);
    private static final Color AMBER_ALERT          = new Color(217, 119, 6);
    private static final Color RED_ACTION           = new Color(220, 38, 38);

    private final JLabel lblStats = new JLabel();

    // 1. Category Dropdown (Pharmacy, School Supply, Warehouse)
    private final JComboBox<String> cmbCategoryFilter = new JComboBox<>(new String[]{
            "All Categories", "Pharmacy", "School Supply", "Warehouse"
    });

    // 2. Search Item Box (Nasa taas ng Buyer Controls)
    private final JTextField txtSearchItem = new JTextField();

    private final DefaultTableModel catalogModel;
    private final JTable catalogTable;

    private final JTextArea txtFifoQueue = new JTextArea(4, 20);
    private final JTextArea txtAlertsAndStack = new JTextArea(5, 20);

    // =========================================================================
    // MAIN DASHBOARD CONSTRUCTOR
    // =========================================================================
    public InventoryApp(String username, String role) {
        setTitle("SmartSupply — Pharmacy & School Inventory | Logged in as: " + username + " [" + role + "]");
        setSize(1210, 720);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_LIGHT);
        setLayout(new BorderLayout(10, 10));

        // === TOP BAR (SAME ORANGE GRADIENT AS LOGIN PANEL) ===
        CustomRoundedPanel top = new CustomRoundedPanel(new BorderLayout(10, 5), PRIMARY_ORANGE_DARK, PRIMARY_ORANGE_LIGHT);
        top.setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel topLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        topLeft.setOpaque(false);

        JLabel brandBadge = new JLabel("🛒 SmartSupply");
        brandBadge.setFont(new Font("Segoe UI Emoji", Font.BOLD, 18));
        brandBadge.setForeground(Color.WHITE);
        topLeft.add(brandBadge);

        lblStats.setForeground(new Color(255, 240, 235));
        lblStats.setFont(new Font("Segoe UI", Font.BOLD, 13));
        topLeft.add(lblStats);

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topRight.setOpaque(false);

        if (role.equals("ADMIN")) {
            JButton btnBench = btn("⚡ Load 1,000 Items", Color.WHITE, PRIMARY_ORANGE_DARK);
            btnBench.addActionListener(e -> {
                JOptionPane.showMessageDialog(this, engine.seed1000Products());
                refreshUI();
            });
            topRight.add(btnBench);
        }

        JButton btnSwitch = btn("Switch Account (Logout)", new Color(153, 27, 27), Color.WHITE);
        btnSwitch.addActionListener(e -> {
            dispose();
            openLoginWindow();
        });
        topRight.add(btnSwitch);

        top.add(topLeft, BorderLayout.WEST);
        top.add(topRight, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // === CENTER: BST ALPHABETICAL CATALOG + CATEGORY DROPDOWN ===
        JPanel center = card("PRODUCT CATALOG (BINARY SEARCH TREE — IN-ORDER TRAVERSAL)");
        JPanel filterRow = new JPanel(new BorderLayout(10, 0));
        filterRow.setOpaque(false);
        filterRow.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel cLbl = new JLabel("Select Category:");
        cLbl.setForeground(TEXT_DARK);
        cLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));

        cmbCategoryFilter.setFont(new Font("Segoe UI", Font.BOLD, 13));
        cmbCategoryFilter.setBackground(INPUT_BG);
        cmbCategoryFilter.setForeground(TEXT_DARK);
        cmbCategoryFilter.setPreferredSize(new Dimension(0, 34));
        cmbCategoryFilter.addActionListener(e -> refreshTable());

        filterRow.add(cLbl, BorderLayout.WEST);
        filterRow.add(cmbCategoryFilter, BorderLayout.CENTER);

        catalogModel = new DefaultTableModel(new String[]{"SKU ID", "Product Name", "Category", "Price", "Stock", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        catalogTable = new JTable(catalogModel);
        catalogTable.setRowHeight(30);
        catalogTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        catalogTable.setBackground(CARD_WHITE);
        catalogTable.setForeground(TEXT_DARK);
        catalogTable.setSelectionBackground(SOFT_ORANGE);
        catalogTable.setSelectionForeground(PRIMARY_ORANGE_DARK);
        catalogTable.setGridColor(BORDER_GRAY);
        catalogTable.setFillsViewportHeight(true);

        catalogTable.getTableHeader().setBackground(INPUT_BG);
        catalogTable.getTableHeader().setForeground(PRIMARY_ORANGE_DARK);
        catalogTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        catalogTable.getTableHeader().setPreferredSize(new Dimension(0, 32));

        // Color-coded Status Column
        catalogTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(CENTER);
                setFont(new Font("Segoe UI", Font.BOLD, 12));
                if (!isSelected) {
                    String val = value != null ? value.toString() : "";
                    c.setForeground(val.contains("LOW") ? AMBER_ALERT : GREEN_ACTION);
                    c.setBackground(CARD_WHITE);
                }
                return c;
            }
        });

        JScrollPane tableScroll = new JScrollPane(catalogTable);
        tableScroll.getViewport().setBackground(CARD_WHITE);
        tableScroll.setBorder(new LineBorder(BORDER_GRAY, 1));

        center.add(filterRow, BorderLayout.NORTH);
        center.add(tableScroll, BorderLayout.CENTER);

        // === RIGHT: SEARCH ITEM (TAAS NG BUYER CONTROLS) + ROLE CONTROLS + ADJUSTED FIFO & ALERTS ===
        JPanel right = new JPanel(new BorderLayout(8, 10));
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(405, 0));

        // Stack para sa Search Item sa itaas ng Buyer/Seller/Admin Controls
        JPanel rightTopStack = new JPanel(new BorderLayout(0, 10));
        rightTopStack.setOpaque(false);

        JPanel searchCard = card("SEARCH ITEM");
        JPanel searchInputWrap = new JPanel(new BorderLayout(8, 0));
        searchInputWrap.setOpaque(false);

        JLabel lblSearch = new JLabel("Item Name:");
        lblSearch.setForeground(TEXT_DARK);
        lblSearch.setFont(new Font("Segoe UI", Font.BOLD, 12));

        txtSearchItem.setBackground(INPUT_BG);
        txtSearchItem.setForeground(TEXT_DARK);
        txtSearchItem.setCaretColor(PRIMARY_ORANGE_LIGHT);
        txtSearchItem.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtSearchItem.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(PRIMARY_ORANGE_LIGHT, 1, true),
                new EmptyBorder(5, 8, 5, 8)
        ));
        txtSearchItem.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                refreshTable();
            }
        });

        searchInputWrap.add(lblSearch, BorderLayout.WEST);
        searchInputWrap.add(txtSearchItem, BorderLayout.CENTER);
        searchCard.add(searchInputWrap, BorderLayout.CENTER);

        rightTopStack.add(searchCard, BorderLayout.NORTH);
        rightTopStack.add(buildRolePanel(username, role), BorderLayout.CENTER);

        right.add(rightTopStack, BorderLayout.NORTH);

        // Adjusted Monitors sa ibaba ng Controls
        JPanel monitors = new JPanel(new GridLayout(2, 1, 6, 10));
        monitors.setOpaque(false);

        JPanel qCard = card("CUSTOMER ORDER LINE (FIFO QUEUE)");
        txtFifoQueue.setEditable(false);
        txtFifoQueue.setBackground(INPUT_BG);
        txtFifoQueue.setForeground(TEXT_DARK);
        txtFifoQueue.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtFifoQueue.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane qScroll = new JScrollPane(txtFifoQueue);
        qScroll.setBorder(new LineBorder(BORDER_GRAY, 1));
        qCard.add(qScroll, BorderLayout.CENTER);

        JPanel hCard = card("LOW-STOCK MIN-HEAP & LIFO UNDO STACK");
        txtAlertsAndStack.setEditable(false);
        txtAlertsAndStack.setBackground(INPUT_BG);
        txtAlertsAndStack.setForeground(AMBER_ALERT);
        txtAlertsAndStack.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtAlertsAndStack.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane hScroll = new JScrollPane(txtAlertsAndStack);
        hScroll.setBorder(new LineBorder(BORDER_GRAY, 1));
        hCard.add(hScroll, BorderLayout.CENTER);

        monitors.add(qCard);
        monitors.add(hCard);
        right.add(monitors, BorderLayout.CENTER);

        JPanel mainWrap = new JPanel(new BorderLayout(12, 12));
        mainWrap.setBackground(BG_LIGHT);
        mainWrap.setBorder(new EmptyBorder(2, 14, 14, 14));
        mainWrap.add(center, BorderLayout.CENTER);
        mainWrap.add(right, BorderLayout.EAST);
        add(mainWrap, BorderLayout.CENTER);

        refreshUI();
    }

    // Dynamic Controls based on Role: BUYER vs SELLER vs ADMIN
    private JPanel buildRolePanel(String user, String role) {
        JPanel p = card(role + " CONTROLS");

        Border fieldBorder = BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_GRAY, 1),
                new EmptyBorder(4, 8, 4, 8)
        );

        if (role.equals("BUYER")) {
            JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
            form.setOpaque(false);

            JLabel lblSelected = new JLabel("(Click a row in table)");
            lblSelected.setForeground(TEXT_MUTED);
            lblSelected.setFont(new Font("Segoe UI", Font.ITALIC, 12));

            catalogTable.getSelectionModel().addListSelectionListener(e -> {
                int r = catalogTable.getSelectedRow();
                if (r >= 0) {
                    lblSelected.setText(catalogModel.getValueAt(r, 1).toString());
                    lblSelected.setForeground(PRIMARY_ORANGE_LIGHT);
                    lblSelected.setFont(new Font("Segoe UI", Font.BOLD, 12));
                }
            });

            JTextField fQty = new JTextField("2");
            fQty.setBackground(INPUT_BG);
            fQty.setForeground(TEXT_DARK);
            fQty.setBorder(fieldBorder);

            JButton btnOrder = btn("🛒 Add to FIFO Order Queue", PRIMARY_ORANGE_LIGHT, Color.WHITE);

            form.add(lbl("Selected Item:"));
            form.add(lblSelected);
            form.add(lbl("Order Quantity:"));
            form.add(fQty);
            form.add(new JLabel());
            form.add(btnOrder);

            btnOrder.addActionListener(e -> {
                int row = catalogTable.getSelectedRow();
                if (row < 0) {
                    JOptionPane.showMessageDialog(this, "Pumili muna ng product sa table!");
                    return;
                }
                String id = (String) catalogModel.getValueAt(row, 0);
                try {
                    int q = Integer.parseInt(fQty.getText().trim());
                    JOptionPane.showMessageDialog(this, engine.placeBuyerOrder(user, id, q));
                    refreshUI();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Invalid quantity!");
                }
            });
            p.add(form, BorderLayout.CENTER);

        } else if (role.equals("SELLER")) {
            JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
            form.setOpaque(false);
            JButton btnServe = btn("▶ Serve Next FIFO Order", GREEN_ACTION, Color.WHITE);
            JButton btnUndo = btn("↩ Undo Last Action (LIFO)", RED_ACTION, Color.WHITE);
            JTextField fRestockQty = new JTextField("10");
            fRestockQty.setBackground(INPUT_BG);
            fRestockQty.setForeground(TEXT_DARK);
            fRestockQty.setBorder(fieldBorder);
            JButton btnRestock = btn("+ Restock Selected", PRIMARY_ORANGE_LIGHT, Color.WHITE);

            btnServe.addActionListener(e -> {
                JOptionPane.showMessageDialog(this, engine.processNextOrder());
                refreshUI();
            });
            btnUndo.addActionListener(e -> {
                JOptionPane.showMessageDialog(this, engine.undoLastAction());
                refreshUI();
            });
            btnRestock.addActionListener(e -> {
                int row = catalogTable.getSelectedRow();
                if (row < 0) {
                    JOptionPane.showMessageDialog(this, "Pumili muna ng item sa table!");
                    return;
                }
                String id = (String) catalogModel.getValueAt(row, 0);
                try {
                    int q = Integer.parseInt(fRestockQty.getText().trim());
                    JOptionPane.showMessageDialog(this, engine.restockItem(id, q));
                    refreshUI();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Invalid number!");
                }
            });

            form.add(btnServe);
            form.add(btnUndo);
            form.add(lbl("Restock Qty (Selected):"));
            form.add(fRestockQty);
            form.add(new JLabel());
            form.add(btnRestock);
            p.add(form, BorderLayout.CENTER);

        } else { // ADMIN
            JPanel form = new JPanel(new GridLayout(5, 2, 6, 6));
            form.setOpaque(false);
            JTextField fName = new JTextField();
            fName.setBackground(INPUT_BG);
            fName.setForeground(TEXT_DARK);
            fName.setBorder(fieldBorder);

            JComboBox<String> fCat = new JComboBox<>(new String[]{"Pharmacy", "School Supply", "Warehouse"});
            fCat.setBackground(INPUT_BG);
            fCat.setForeground(TEXT_DARK);

            JTextField fPrice = new JTextField("150");
            fPrice.setBackground(INPUT_BG);
            fPrice.setForeground(TEXT_DARK);
            fPrice.setBorder(fieldBorder);

            JTextField fStock = new JTextField("20");
            fStock.setBackground(INPUT_BG);
            fStock.setForeground(TEXT_DARK);
            fStock.setBorder(fieldBorder);

            JButton btnAdd = btn("+ Add New Product", PRIMARY_ORANGE_LIGHT, Color.WHITE);
            JButton btnUndo = btn("↩ Undo (LIFO)", RED_ACTION, Color.WHITE);

            btnAdd.addActionListener(e -> {
                if (fName.getText().trim().isEmpty()) {
                    return;
                }
                String id = "SKU-" + (skuCounter++);
                try {
                    double pr = Double.parseDouble(fPrice.getText().trim());
                    int st = Integer.parseInt(fStock.getText().trim());
                    JOptionPane.showMessageDialog(this, engine.addProduct(id, fName.getText().trim(), (String) fCat.getSelectedItem(), pr, st));
                    fName.setText("");
                    refreshUI();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Invalid price/stock!");
                }
            });
            btnUndo.addActionListener(e -> {
                JOptionPane.showMessageDialog(this, engine.undoLastAction());
                refreshUI();
            });

            form.add(lbl("Product Name:"));
            form.add(fName);
            form.add(lbl("Category:"));
            form.add(fCat);
            form.add(lbl("Price (₱):"));
            form.add(fPrice);
            form.add(lbl("Initial Stock:"));
            form.add(fStock);
            form.add(btnUndo);
            form.add(btnAdd);
            p.add(form, BorderLayout.CENTER);
        }
        return p;
    }

    private void refreshTable() {
        String selectedCategory = (String) cmbCategoryFilter.getSelectedItem();
        String searchKeyword = txtSearchItem.getText().trim().toLowerCase();

        List<InventoryEngine.Product> items = engine.catalogTree.searchInOrder(searchKeyword);

        catalogModel.setRowCount(0);
        int count = 0;
        for (InventoryEngine.Product p : items) {
            if (selectedCategory != null && !selectedCategory.equals("All Categories")) {
                if (!p.category.equalsIgnoreCase(selectedCategory)) {
                    continue;
                }
            }
            if (!searchKeyword.isEmpty()) {
                if (!p.name.toLowerCase().contains(searchKeyword) && !p.id.toLowerCase().contains(searchKeyword)) {
                    continue;
                }
            }

            String status = p.stock <= 15 ? "LOW STOCK" : "In Stock";
            catalogModel.addRow(new Object[]{p.id, p.name, p.category, String.format("₱%.2f", p.price), p.stock, status});
            count++;
            if (count >= 50) break;
        }
    }

    private void refreshUI() {
        lblStats.setText(String.format("  |   Total Products: %d   |   Pending Orders (FIFO): %d   |   Low-Stock Alerts: %d   |   Sales: ₱%.2f",
                engine.productTable.size(), engine.orderQueue.size(), engine.lowStockHeap.size(), engine.getTotalRevenue()));
        refreshTable();

        StringBuilder qSb = new StringBuilder();
        List<FifoLifoStructures.Order> orders = engine.orderQueue.getAllPending();
        if (orders.isEmpty()) {
            qSb.append("No pending buyer orders in queue.\n(Login as 'Jonalyn Bautista' to place an order!)");
        }
        for (FifoLifoStructures.Order o : orders) {
            qSb.append(String.format("[%s] %s ordered %dx %s (₱%.2f)\n", o.orderId, o.buyerName, o.qty, o.itemName, o.total));
        }
        txtFifoQueue.setText(qSb.toString());

        StringBuilder hSb = new StringBuilder("=== MIN-HEAP PRIORITY ALERTS (Lowest First) ===\n");
        List<InventoryEngine.Product> alerts = engine.lowStockHeap.getSortedAlerts();
        for (int i = 0; i < Math.min(5, alerts.size()); i++) {
            InventoryEngine.Product p = alerts.get(i);
            hSb.append(String.format("[!] %s (%s) — ONLY %d LEFT!\n", p.name, p.id, p.stock));
        }
        hSb.append("\n=== LIFO UNDO STACK (Recent Stock History) ===\n");
        for (FifoLifoStructures.StockAction a : engine.undoStack.newestFirst()) {
            hSb.append("• ").append(a.description).append("\n");
        }
        txtAlertsAndStack.setText(hSb.toString());
    }

    private JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(6, 8));
        p.setBackground(CARD_WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(new LineBorder(BORDER_GRAY, 1, true), new EmptyBorder(10, 12, 10, 12)));
        JLabel l = new JLabel(title);
        l.setForeground(PRIMARY_ORANGE_LIGHT);
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        p.add(l, BorderLayout.NORTH);
        return p;
    }

    private JButton btn(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("Segoe UI Emoji", Font.BOLD, 12));
        return b;
    }

    private JLabel lbl(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(TEXT_DARK);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return l;
    }

    // =========================================================================
    // 3-ROLE HASH TABLE LOGIN (ONLINE SHOP SPLIT-SCREEN DESIGN)
    // =========================================================================
    public static void openLoginWindow() {
        InventoryHashTable<String> users = new InventoryHashTable<>(16);
        users.put("rowel gueta", "1234:ADMIN");
        users.put("nedjie gabas", "1234:SELLER");
        users.put("jonalyn bautista", "1234:BUYER");

        Color BRAND_TEXT_COLOR = new Color(255, 230, 225);

        JFrame login = new JFrame("SmartSupply — 3-Role Login");
        login.setSize(820, 510);
        login.setDefaultCloseOperation(EXIT_ON_CLOSE);
        login.setLocationRelativeTo(null);
        login.setResizable(false);

        JPanel mainSplit = new JPanel(new GridLayout(1, 2));
        mainSplit.setBackground(Color.WHITE);

        // --- KALIWANG PANEL: BRANDING (GRADIENT) ---
        CustomRoundedPanel brandPanel = new CustomRoundedPanel(new GridBagLayout(), PRIMARY_ORANGE_DARK, PRIMARY_ORANGE_LIGHT);
        GridBagConstraints bGbc = new GridBagConstraints();
        bGbc.gridx = 0;
        bGbc.insets = new Insets(10, 30, 10, 30);

        JLabel iconLbl = new JLabel("🛒");
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 80));
        iconLbl.setForeground(Color.WHITE);
        bGbc.gridy = 0;
        brandPanel.add(iconLbl, bGbc);

        JLabel brandTitle = new JLabel("SmartSupply");
        brandTitle.setFont(new Font("Segoe UI", Font.BOLD, 38));
        brandTitle.setForeground(Color.WHITE);
        bGbc.gridy = 1;
        bGbc.insets = new Insets(15, 30, 5, 30);
        brandPanel.add(brandTitle, bGbc);

        JLabel brandSub1 = new JLabel("Pharmacy & School Supplies");
        brandSub1.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        brandSub1.setForeground(BRAND_TEXT_COLOR);
        bGbc.gridy = 2;
        bGbc.insets = new Insets(0, 30, 0, 30);
        brandPanel.add(brandSub1, bGbc);

        JLabel brandSub2 = new JLabel("Online Inventory Hub");
        brandSub2.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        brandSub2.setForeground(BRAND_TEXT_COLOR);
        bGbc.gridy = 3;
        brandPanel.add(brandSub2, bGbc);

        // --- KANANG PANEL: NAKA-ALIGN NA LOGIN FORM ---
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(50, 60, 50, 60));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel header = new JLabel("Welcome Back!");
        header.setFont(new Font("Segoe UI", Font.BOLD, 32));
        header.setForeground(TEXT_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 8, 0);
        formPanel.add(header, gbc);

        JLabel subHeader = new JLabel("Sign in to access your SmartSupply dashboard");
        subHeader.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subHeader.setForeground(TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 35, 0);
        formPanel.add(subHeader, gbc);

        Border inputBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        );

        // 1. Role Dropdown
        JLabel l1 = new JLabel("Quick Select Role");
        l1.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l1.setForeground(TEXT_DARK);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        formPanel.add(l1, gbc);

        JComboBox<String> quickRole = new JComboBox<>(new String[]{
                "Buyer — Jonalyn Bautista",
                "Seller — Nedjie Gabas",
                "Admin — Rowel Gueta"
        });
        quickRole.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        quickRole.setBackground(INPUT_BG);
        quickRole.setForeground(TEXT_DARK);
        quickRole.setPreferredSize(new Dimension(0, 42));
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 15, 0);
        formPanel.add(quickRole, gbc);

        // 2. Username Field
        JLabel l2 = new JLabel("Username");
        l2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l2.setForeground(TEXT_DARK);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 5, 0);
        formPanel.add(l2, gbc);

        JTextField txtUser = new JTextField("Jonalyn Bautista");
        txtUser.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtUser.setBackground(INPUT_BG);
        txtUser.setForeground(TEXT_DARK);
        txtUser.setBorder(inputBorder);
        txtUser.setPreferredSize(new Dimension(0, 42));

        quickRole.addActionListener(e -> {
            String selected = (String) quickRole.getSelectedItem();
            if (selected != null && selected.contains("—")) {
                txtUser.setText(selected.split("—")[1].trim());
            }
        });

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 15, 0);
        formPanel.add(txtUser, gbc);

        // 3. Password Field
        JLabel l3 = new JLabel("Password (1234)");
        l3.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l3.setForeground(TEXT_DARK);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 5, 0);
        formPanel.add(l3, gbc);

        JPasswordField txtPass = new JPasswordField("1234");
        txtPass.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtPass.setBackground(INPUT_BG);
        txtPass.setForeground(TEXT_DARK);
        txtPass.setBorder(inputBorder);
        txtPass.setPreferredSize(new Dimension(0, 42));

        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 30, 0);
        formPanel.add(txtPass, gbc);

        // 4. Login Button
        JButton btnLogin = new JButton("LOGIN →");
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setBackground(PRIMARY_ORANGE_LIGHT);
        btnLogin.setFocusPainted(false);
        btnLogin.setBorderPainted(false);
        btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogin.setPreferredSize(new Dimension(0, 48));

        btnLogin.setBorder(new LineBorder(PRIMARY_ORANGE_LIGHT) {
            @Override
            public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(c.getBackground());
                g2.fill(new RoundRectangle2D.Double(x, y, width - 1, height - 1, 20, 20));
            }
        });

        btnLogin.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btnLogin.setBackground(HOVER_ORANGE);
            }

            public void mouseExited(MouseEvent e) {
                btnLogin.setBackground(PRIMARY_ORANGE_LIGHT);
            }
        });

        ActionListener performLogin = e -> {
            String rawName = txtUser.getText().trim();
            String u = rawName.toLowerCase();
            String p = new String(txtPass.getPassword());
            String rec = users.get(u);
            if (rec != null && rec.startsWith(p + ":")) {
                login.dispose();
                new InventoryApp(rawName, rec.split(":")[1]).setVisible(true);
            } else {
                JOptionPane.showMessageDialog(login, "Invalid login! Use Rowel Gueta, Nedjie Gabas, or Jonalyn Bautista (pass: 1234)");
            }
        };

        btnLogin.addActionListener(performLogin);
        txtPass.addActionListener(performLogin);

        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 0, 0);
        formPanel.add(btnLogin, gbc);

        mainSplit.add(brandPanel);
        mainSplit.add(formPanel);

        login.add(mainSplit);
        login.setVisible(true);
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        SwingUtilities.invokeLater(InventoryApp::openLoginWindow);
    }
}

// Helper class para sa gradient background ng brand panel at dashboard header
class CustomRoundedPanel extends JPanel {

    private Color color1;
    private Color color2;

    public CustomRoundedPanel(LayoutManager layout, Color color1, Color color2) {
        super(layout);
        this.color1 = color1;
        this.color2 = color2;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gp = new GradientPaint(0, 0, color1, getWidth(), getHeight(), color2);
        g2.setPaint(gp);
        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 0, 0));
    }
}