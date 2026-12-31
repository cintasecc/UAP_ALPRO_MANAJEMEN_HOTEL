package ui;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.Enums.*;
import model.User;
import service.*;

/** Manajemen customer oleh Admin/Receptionist; pencarian memakai Linear Search. */
class CustomerPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final JTable table = Ui.table("ID", "Nama", "Email", "Telepon", "Alamat");
    private final JComboBox<String> by = new JComboBox<>(new String[]{"Nama", "Nomor telepon"});
    private final JTextField query = Ui.field(14);
    private final JLabel info = Ui.muted(" ");
    private List<User> shown = new ArrayList<>();

    public CustomerPanel(HotelService hotel) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading("Data Customer"), BorderLayout.NORTH);
        JPanel tools = new JPanel(new GridLayout(0, 1)); tools.setOpaque(false);
        tools.add(Ui.row(Ui.bold("Cari (Linear Search) berdasarkan:"), by, query, Ui.button("Cari", this::search), Ui.ghost("Reset", () -> { query.setText(""); refresh(); })));
        tools.add(Ui.row(Ui.button("Tambah", this::add), Ui.button("Ubah", this::edit), Ui.danger("Hapus", this::delete)));
        JPanel c = new JPanel(new BorderLayout(0, 8)); c.setOpaque(false);
        c.add(tools, BorderLayout.NORTH); c.add(Ui.scroll(table), BorderLayout.CENTER); c.add(info, BorderLayout.SOUTH);
        add(c, BorderLayout.CENTER);
        query.addActionListener(e -> search());
    }

    @Override public void refresh() { show(hotel.listCustomers(), "Total " + hotel.listCustomers().size() + " customer."); }

    private void show(List<User> list, String note) {
        shown = list;
        List<Object[]> rows = new ArrayList<>();
        for (User u : list) rows.add(new Object[]{u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getAddress()});
        Ui.setRows(table, rows);
        info.setText(note);
    }

    private void search() {
        String q = query.getText();
        Ui.run(this, () -> by.getSelectedIndex() == 0 ? hotel.searchByName(q) : hotel.searchByPhone(q),
                list -> show(list, list.size() + " hasil. " + hotel.linearStats() + " " + algorithm.LinearSearch.COMPLEXITY));
    }

    private User selected() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.warn(this, "Pilih satu customer terlebih dahulu."); return null; }
        return shown.get(r);
    }

    private void add() {
        String[] f = PersonForm.show(this, "Tambah Customer", null, true);
        if (f != null) Ui.run(this, () -> hotel.createCustomer(f[0], f[1], f[2], f[3], f[4]), () -> { Ui.info(this, "Customer ditambahkan."); refresh(); });
    }

    private void edit() {
        User u = selected();
        if (u == null) return;
        String[] f = PersonForm.show(this, "Ubah Customer " + u.getId(), u, false);
        if (f != null) Ui.run(this, () -> hotel.updateCustomer(u.getId(), f[0], f[1], f[2], f[3]), () -> { Ui.info(this, "Data customer diperbarui."); refresh(); });
    }

    private void delete() {
        User u = selected();
        if (u == null || !Ui.confirm(this, "Hapus customer " + u.getFullName() + "?")) return;
        Ui.run(this, () -> hotel.deleteCustomer(u.getId()), () -> { Ui.info(this, "Customer dihapus."); refresh(); });
    }
}

/** Pengelolaan akun Receptionist (Admin). */
class StaffPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final JTable table = Ui.table("ID", "Nama", "Email", "Telepon", "Alamat");
    private List<User> shown = new ArrayList<>();

    public StaffPanel(HotelService hotel) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading("Akun Receptionist"), BorderLayout.NORTH);
        JPanel c = new JPanel(new BorderLayout(0, 8)); c.setOpaque(false);
        c.add(Ui.row(Ui.button("Tambah", this::add), Ui.button("Ubah", this::edit), Ui.danger("Hapus", this::delete)), BorderLayout.NORTH);
        c.add(Ui.scroll(table), BorderLayout.CENTER);
        add(c, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        shown = hotel.listReceptionists();
        List<Object[]> rows = new ArrayList<>();
        for (User u : shown) rows.add(new Object[]{u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getAddress()});
        Ui.setRows(table, rows);
    }

    private User selected() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.warn(this, "Pilih satu akun terlebih dahulu."); return null; }
        return shown.get(r);
    }

    private void add() {
        String[] f = PersonForm.show(this, "Tambah Receptionist", null, true);
        if (f != null) Ui.run(this, () -> hotel.createReceptionist(f[0], f[1], f[2], f[3], f[4]), () -> { Ui.info(this, "Akun receptionist dibuat."); refresh(); });
    }

    private void edit() {
        User u = selected();
        if (u == null) return;
        String[] f = PersonForm.show(this, "Ubah Receptionist " + u.getId(), u, false);
        if (f != null) Ui.run(this, () -> hotel.updateReceptionist(u.getId(), f[0], f[1], f[2], f[3], f[4]), () -> { Ui.info(this, "Akun diperbarui."); refresh(); });
    }

    private void delete() {
        User u = selected();
        if (u == null || !Ui.confirm(this, "Hapus akun " + u.getFullName() + "?")) return;
        Ui.run(this, () -> hotel.deleteReceptionist(u.getId()), () -> { Ui.info(this, "Akun dihapus."); refresh(); });
    }
}

/** Profil customer: lihat/ubah data dan ganti password. */
class ProfilePanel extends JPanel implements Page {
    private final HotelService hotel;
    private final JTextField name = Ui.field(24), email = Ui.field(24), phone = Ui.field(24), address = Ui.field(24);
    private final JPasswordField oldPw = new JPasswordField(20), newPw = new JPasswordField(20);
    private final JLabel idLabel = Ui.muted(" ");

    public ProfilePanel(HotelService hotel) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading("Profil Saya"), BorderLayout.NORTH);
        JPanel box = new JPanel(new GridLayout(1, 2, 24, 0)); box.setOpaque(false);
        JPanel a = new JPanel(new BorderLayout(0, 8)); a.setOpaque(false);
        a.add(idLabel, BorderLayout.NORTH);
        a.add(Ui.form("Nama lengkap", name, "Email", email, "No. telepon", phone, "Alamat", address), BorderLayout.CENTER);
        a.add(Ui.row(Ui.button("Simpan Profil", this::save)), BorderLayout.SOUTH);
        JPanel b = new JPanel(new BorderLayout(0, 8)); b.setOpaque(false);
        b.add(Ui.bold("Ganti password"), BorderLayout.NORTH);
        b.add(Ui.form("Password lama", oldPw, "Password baru", newPw), BorderLayout.CENTER);
        b.add(Ui.row(Ui.button("Ubah Password", this::changePassword)), BorderLayout.SOUTH);
        box.add(a); box.add(b);
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false);
        wrap.add(box, BorderLayout.NORTH);
        add(wrap, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        User u = hotel.myProfile();
        idLabel.setText("ID akun: " + u.getId() + "  |  Role: " + u.getRole());
        name.setText(u.getFullName()); email.setText(u.getEmail()); phone.setText(u.getPhone()); address.setText(u.getAddress());
    }

    private void save() {
        User u = hotel.myProfile();
        Ui.run(this, () -> hotel.updateCustomer(u.getId(), name.getText(), email.getText(), phone.getText(), address.getText()),
                r -> Ui.info(this, "Profil diperbarui."));
    }

    private void changePassword() {
        String o = new String(oldPw.getPassword()), n = new String(newPw.getPassword());
        Ui.run(this, () -> hotel.auth.changePassword(o, n), () -> { oldPw.setText(""); newPw.setText(""); Ui.info(this, "Password berhasil diubah."); });
    }
}

/** Dialog isian data orang (customer/receptionist). Mengembalikan {nama, email, telepon, alamat, password} atau null jika dibatalkan. */
final class PersonForm {
    private PersonForm() {}

    public static String[] show(Component parent, String title, User existing, boolean passwordRequired) {
        JTextField name = new JTextField(existing == null ? "" : existing.getFullName(), 24);
        JTextField email = new JTextField(existing == null ? "" : existing.getEmail(), 24);
        JTextField phone = new JTextField(existing == null ? "" : existing.getPhone(), 24);
        JTextField address = new JTextField(existing == null ? "" : existing.getAddress(), 24);
        JPasswordField pw = new JPasswordField(24);
        JPanel p = Ui.form("Nama lengkap", name, "Email", email, "No. telepon", phone, "Alamat", address,
                passwordRequired ? "Password" : "Password baru (opsional)", pw);
        if (JOptionPane.showConfirmDialog(parent, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return null;
        return new String[]{name.getText(), email.getText(), phone.getText(), address.getText(), new String(pw.getPassword())};
    }
}
