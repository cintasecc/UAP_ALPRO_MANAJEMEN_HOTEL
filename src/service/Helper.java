package service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Collection;
import java.util.Locale;
import java.util.regex.Pattern;

/** Fungsi bantu: validasi input, tanggal, format rupiah, pembuatan ID, dan hash password. */
public final class Helper {
    // STRICT supaya tanggal seperti 31-02-2026 ditolak
    public static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter TANGGAL_JAM = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern TELEPON = Pattern.compile("^\\+?[0-9]{8,15}$");

    private Helper() {}

    // ---------- validasi input ----------
    public static String text(String s, String label, int min, int max) {
        String v = s == null ? "" : s.trim();
        if (v.length() < min) throw new IllegalArgumentException(label + (min <= 1 ? " wajib diisi." : " minimal " + min + " karakter."));
        if (v.length() > max) throw new IllegalArgumentException(label + " maksimal " + max + " karakter.");
        return v;
    }
    public static String name(String s) { return text(s, "Nama lengkap", 3, 60); }
    public static String address(String s) { return text(s, "Alamat", 3, 120); }

    public static String email(String s) {
        String v = text(s, "Email", 1, 80);
        if (!EMAIL.matcher(v).matches()) throw new IllegalArgumentException("Format email tidak valid.");
        return v;
    }

    public static String phone(String s) {
        String v = text(s, "Nomor telepon", 1, 20).replace(" ", "").replace("-", "");
        if (!TELEPON.matcher(v).matches()) throw new IllegalArgumentException("Nomor telepon harus 8-15 digit angka.");
        return v;
    }

    public static String password(String s) {
        if (s == null || s.length() < 8) throw new IllegalArgumentException("Password minimal 8 karakter.");
        boolean huruf = false, angka = false;
        for (char c : s.toCharArray()) { if (Character.isLetter(c)) huruf = true; if (Character.isDigit(c)) angka = true; }
        if (!huruf || !angka) throw new IllegalArgumentException("Password harus mengandung huruf dan angka.");
        return s;
    }

    // ---------- tanggal dan uang ----------
    /** Aturan overlap: tanggal check-out adalah batas akhir, malam check-out tidak dihitung. */
    public static boolean overlaps(LocalDate newIn, LocalDate newOut, LocalDate oldIn, LocalDate oldOut) {
        return newIn.isBefore(oldOut) && newOut.isAfter(oldIn);
    }

    public static long nights(LocalDate in, LocalDate out) { return ChronoUnit.DAYS.between(in, out); }

    /** Jumlah malam dari [in, out) yang jatuh di dalam [from, to). */
    public static long overlapNights(LocalDate in, LocalDate out, LocalDate from, LocalDate to) {
        LocalDate s = in.isAfter(from) ? in : from;
        LocalDate e = out.isBefore(to) ? out : to;
        return Math.max(0, ChronoUnit.DAYS.between(s, e));
    }

    public static LocalDate parseDate(String text) {
        try { return LocalDate.parse(text.trim(), TANGGAL); }
        catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Format tanggal harus dd-MM-yyyy (contoh 25-12-2026).");
        }
    }

    public static String fmt(LocalDate d) { return d == null ? "-" : TANGGAL.format(d); }
    public static String fmt(LocalDateTime d) { return d == null ? "-" : TANGGAL_JAM.format(d); }

    public static String rupiah(long jumlah) {
        return "Rp " + NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(jumlah);
    }

    // ---------- ID ----------
    /** ID berikutnya berformat PREFIX-0001, dihitung dari angka terbesar yang sudah ada. */
    public static String nextId(String prefix, Collection<String> idAda) {
        int max = 0;
        String awal = prefix + "-";
        for (String id : idAda) {
            if (id != null && id.startsWith(awal)) {
                try { max = Math.max(max, Integer.parseInt(id.substring(awal.length()))); }
                catch (NumberFormatException e) { /* bukan format angka, lewati */ }
            }
        }
        return String.format("%s-%04d", prefix, max + 1);
    }

    // ---------- password: PBKDF2 + salt per akun ----------
    public static String newSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String saltBase64) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(saltBase64), 65536, 256);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(h);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Algoritma hash tidak tersedia di JDK ini.", e);
        }
    }

    public static boolean verify(String password, String saltBase64, String hashTersimpan) {
        return MessageDigest.isEqual(hash(password, saltBase64).getBytes(), hashTersimpan.getBytes());
    }
}
