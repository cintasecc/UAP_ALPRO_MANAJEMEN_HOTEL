package ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.Enums.*;
import model.User;
import service.*;

public class LoginFrame extends JFrame {
    private final HotelService hotel;
    private final JTextField email = new JTextField(22);
    private final JPasswordField password = new JPasswordField(22);

    public LoginFrame(HotelService hotel) {
        super("Hotel Management System - Login");
        this.hotel = hotel;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel root = new JPanel(new GridLayout(1, 2));

        JPanel left = new JPanel(new GridBagLayout());
        left.setBackground(Ui.NAVY);
        JLabel brand = new JLabel("<html><div style='text-align:center;color:white'><span style='font-size:30px'><b>HOTEL</b></span><br>"
                + "<span style='font-size:15px'>Management System</span><br><br>"
                + "<span style='font-size:11px;color:#C9A227'>Kelola kamar, reservasi, dan pembayaran<br>dalam satu aplikasi</span></div></html>");
        left.add(brand);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Color.WHITE);
        JPanel box = new JPanel(new BorderLayout(0, 12));
        box.setOpaque(false); box.setBorder(new EmptyBorder(20, 30, 20, 30));
        box.add(Ui.heading("Masuk ke akun Anda"), BorderLayout.NORTH);
        JPanel form = Ui.form("Email", email, "Password", password);
        box.add(form, BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        JButton login = Ui.button("Login", this::doLogin);
        actions.add(login);
        actions.add(Ui.ghost("Daftar sebagai Customer", () -> new RegisterFrame(this, hotel).setVisible(true)));
        JLabel hint = Ui.muted("<html><small>Demo: admin@hotel.local / Admin123!<br>resepsionis1@hotel.local / Resep123!<br>budi.santoso@mail.com / Customer123!</small></html>");
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false); south.add(actions, BorderLayout.NORTH); south.add(hint, BorderLayout.SOUTH);
        box.add(south, BorderLayout.SOUTH);
        right.add(box);

        root.add(left); root.add(right);
        setContentPane(root);
        getRootPane().setDefaultButton(login);
        setSize(820, 440); setResizable(false); setLocationRelativeTo(null);
    }

    private void doLogin() {
        String e = email.getText(), p = new String(password.getPassword());
        Ui.run(this, () -> hotel.auth.login(e, p), this::openDashboard);
    }

    private void openDashboard(User u) {
        password.setText("");
        BaseDashboard d = u.getRole() == Role.ADMIN ? new AdminDashboard(hotel, u)
                : u.getRole() == Role.RECEPTIONIST ? new ReceptionistDashboard(hotel, u) : new CustomerDashboard(hotel, u);
        dispose();
        d.setVisible(true);
        d.show("dashboard");
    }
}

/** Registrasi publik: hanya menghasilkan akun CUSTOMER. */
class RegisterFrame extends JDialog {
    public RegisterFrame(Frame owner, HotelService hotel) {
        super(owner, "Registrasi Customer", true);
        JTextField name = new JTextField(24), email = new JTextField(24), phone = new JTextField(24), address = new JTextField(24);
        JPasswordField pw = new JPasswordField(24), pw2 = new JPasswordField(24);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBorder(new EmptyBorder(16, 20, 16, 20));
        p.add(Ui.heading("Buat akun baru"), BorderLayout.NORTH);
        p.add(Ui.form("Nama lengkap", name, "Email", email, "No. telepon", phone, "Alamat", address,
                "Password", pw, "Ulangi password", pw2), BorderLayout.CENTER);
        JLabel note = Ui.muted("<html><small>Password minimal 8 karakter, mengandung huruf dan angka.</small></html>");
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(note, BorderLayout.NORTH);
        south.add(Ui.row(Ui.button("Daftar", () -> Ui.run(this,
                () -> hotel.auth.register(name.getText(), email.getText(), phone.getText(), address.getText(),
                        new String(pw.getPassword()), new String(pw2.getPassword())),
                c -> { Ui.info(this, "Registrasi berhasil. Silakan login dengan email " + c.getEmail() + "."); dispose(); })),
                Ui.ghost("Batal", this::dispose)), BorderLayout.SOUTH);
        p.add(south, BorderLayout.SOUTH);
        setContentPane(p);
        pack(); setLocationRelativeTo(owner);
    }
}
