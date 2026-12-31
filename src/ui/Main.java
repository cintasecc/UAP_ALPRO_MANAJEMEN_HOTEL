package ui;

import service.DataManager;
import service.HotelService;

import javax.swing.*;

/** Titik masuk aplikasi. Jalankan dari folder utama proyek (yang berisi folder data), atau beri nama folder data sebagai argumen. */
public class Main {
    public static void main(String[] args) {
        Ui.installLookAndFeel();
        String folderData = args.length > 0 ? args[0] : "data";
        // Data dimuat di thread terpisah, jendela login dibuka di Event Dispatch Thread
        new Thread(() -> {
            try {
                HotelService hotel = new HotelService(new DataManager(folderData));
                hotel.expireHolds();      // lepaskan hold yang sudah lewat waktu
                hotel.processNoShows();   // proses tamu yang tidak datang
                SwingUtilities.invokeLater(() -> new LoginFrame(hotel).setVisible(true));
            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(null, "Aplikasi gagal dimulai:\n" + e.getMessage(), "Kesalahan Data", JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                });
            }
        }).start();
    }
}
