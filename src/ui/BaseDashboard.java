package ui;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.User;
import service.*;

/** Kerangka dashboard: sidebar navigasi, header pengguna, dan konten CardLayout. */
public abstract class BaseDashboard extends JFrame {
    protected final HotelService hotel;
    protected final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel sidebar = new JPanel();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, JComponent> pages = new LinkedHashMap<>();
    private String current;
    private final Timer maintenance;

    protected BaseDashboard(HotelService hotel, User user, String roleTitle) {
        super("Hotel Management System - " + roleTitle);
        this.hotel = hotel; this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 720); setMinimumSize(new Dimension(980, 600)); setLocationRelativeTo(null);

        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Ui.NAVY); sidebar.setBorder(new EmptyBorder(14, 10, 14, 10));
        JLabel brand = new JLabel("<html><b style='font-size:15px'>HOTEL</b><br>Management System</html>");
        brand.setForeground(Color.WHITE); brand.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(brand); sidebar.add(Box.createVerticalStrut(18));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE); header.setBorder(new EmptyBorder(8, 16, 8, 16));
        JLabel who = new JLabel(user.getFullName() + "  |  " + roleTitle);
        who.setFont(Ui.BOLD);
        header.add(who, BorderLayout.WEST);
        header.add(Ui.ghost("Logout", this::logout), BorderLayout.EAST);

        content.setBackground(Ui.BG);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(sidebar, BorderLayout.WEST);
        getContentPane().add(header, BorderLayout.NORTH);
        getContentPane().add(content, BorderLayout.CENTER);

        // Pemeliharaan berkala: lepas hold kedaluwarsa dan proses no-show (di luar EDT).
        maintenance = new Timer(30_000, e -> Ui.run(this, () -> hotel.expireHolds() + hotel.processNoShows(),
                changed -> { if (changed > 0) refreshCurrent(); }));
        maintenance.start();
    }

    protected void addPage(String key, String label, JComponent page) {
        pages.put(key, page);
        content.add(page, key);
        JButton b = new JButton(label);
        b.setAlignmentX(LEFT_ALIGNMENT); b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        b.setHorizontalAlignment(SwingConstants.LEFT); b.setForeground(Color.WHITE); b.setBackground(Ui.NAVY);
        b.setBorderPainted(false); b.setFocusPainted(false); b.setFont(Ui.BASE);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> show(key));
        navButtons.put(key, b);
        sidebar.add(b); sidebar.add(Box.createVerticalStrut(3));
    }

    public void show(String key) {
        current = key;
        for (Map.Entry<String, JButton> e : navButtons.entrySet()) {
            boolean on = e.getKey().equals(key);
            e.getValue().setBackground(on ? Ui.GOLD : Ui.NAVY);
            e.getValue().setForeground(on ? Ui.NAVY_DARK : Color.WHITE);
            e.getValue().setOpaque(true);
        }
        JComponent p = pages.get(key);
        if (p instanceof Page pg) pg.refresh();
        cards.show(content, key);
    }

    protected void refreshCurrent() {
        if (current != null && pages.get(current) instanceof Page pg) pg.refresh();
    }

    protected void logout() {
        maintenance.stop();
        hotel.auth.logout();
        dispose();
        new LoginFrame(hotel).setVisible(true);
    }

    public String currentPage() { return current; }
}

/** Halaman dashboard yang memuat ulang datanya setiap kali ditampilkan. */
interface Page {
    void refresh();
}
