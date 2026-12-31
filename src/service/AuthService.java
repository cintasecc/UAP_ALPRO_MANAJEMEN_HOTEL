package service;

import model.Customer;
import model.Enums.Role;
import model.User;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/** Login, registrasi, dan sesi pengguna (timeout 30 menit tanpa aktivitas). */
public class AuthService {
    private static final Duration BATAS_DIAM = Duration.ofMinutes(30);

    private final DataManager data;
    private User sekarang;
    private LocalDateTime aktivitasTerakhir;

    public AuthService(DataManager data) { this.data = data; }

    public synchronized User login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty())
            throw new IllegalArgumentException("Email dan password wajib diisi.");
        User u = data.cariUserByEmail(email);
        if (u == null || !Helper.verify(password, u.getSalt(), u.getPasswordHash()))
            throw new IllegalArgumentException("Email atau password salah.");
        sekarang = u;
        aktivitasTerakhir = LocalDateTime.now();
        return u;
    }

    public synchronized void logout() { sekarang = null; aktivitasTerakhir = null; }

    public synchronized Optional<User> currentUser() { return Optional.ofNullable(sekarang); }

    /** Pengguna aktif; melempar SecurityException jika belum login atau sesi sudah habis. */
    public synchronized User requireLogin() {
        if (sekarang == null) throw new SecurityException("Silakan login terlebih dahulu.");
        if (Duration.between(aktivitasTerakhir, LocalDateTime.now()).compareTo(BATAS_DIAM) > 0) {
            sekarang = null;
            throw new SecurityException("Sesi berakhir karena tidak aktif. Silakan login kembali.");
        }
        aktivitasTerakhir = LocalDateTime.now();
        return sekarang;
    }

    /** Pastikan pengguna login dengan salah satu role yang diizinkan. */
    public User require(Role... roles) {
        User u = requireLogin();
        for (Role r : roles) if (u.getRole() == r) return u;
        throw new SecurityException("Anda tidak memiliki akses untuk operasi ini.");
    }

    public static boolean isStaff(User u) { return u.getRole() == Role.ADMIN || u.getRole() == Role.RECEPTIONIST; }

    /** Registrasi publik: akun yang dibuat selalu CUSTOMER. */
    public Customer register(String nama, String email, String telepon, String alamat, String password, String ulangi) {
        String n = Helper.name(nama), e = Helper.email(email), p = Helper.phone(telepon), a = Helper.address(alamat);
        Helper.password(password);
        if (!password.equals(ulangi)) throw new IllegalArgumentException("Konfirmasi password tidak sama.");
        synchronized (data.users) {
            if (data.cariUserByEmail(e) != null) throw new IllegalArgumentException("Email sudah terdaftar.");
            String salt = Helper.newSalt();
            Customer c = new Customer(data.idUserBaru(), n, e, p, a, Helper.hash(password, salt), salt);
            data.users.add(c);
            data.simpanUsers();
            return c;
        }
    }

    public void changePassword(String lama, String baru) {
        User u = requireLogin();
        if (!Helper.verify(lama, u.getSalt(), u.getPasswordHash())) throw new IllegalArgumentException("Password lama salah.");
        Helper.password(baru);
        String salt = Helper.newSalt();
        u.setSalt(salt);
        u.setPasswordHash(Helper.hash(baru, salt));
        data.simpanUsers();
    }
}
