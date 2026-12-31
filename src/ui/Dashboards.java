package ui;

import model.User;
import service.*;

class AdminDashboard extends BaseDashboard {
    public AdminDashboard(HotelService hotel, User user) {
        super(hotel, user, "Admin");
        addPage("dashboard", "Dashboard", new DashboardPanel(hotel));
        addPage("rooms", "Kelola Kamar", new RoomPanel(hotel));
        addPage("availability", "Ketersediaan Kamar", new AvailabilityPanel(hotel));
        addPage("reservations", "Reservasi", new ReservationPanel(hotel));
        addPage("payments", "Pembayaran", new PaymentPanel(hotel));
        addPage("customers", "Customer", new CustomerPanel(hotel));
        addPage("staff", "Akun Receptionist", new StaffPanel(hotel));
        addPage("reports", "Laporan", new ReportPanel(hotel));
        addPage("algorithms", "Algoritma", new AlgorithmPanel(hotel));
    }
}

class ReceptionistDashboard extends BaseDashboard {
    public ReceptionistDashboard(HotelService hotel, User user) {
        super(hotel, user, "Receptionist");
        BookingPanel booking = new BookingPanel(hotel);
        booking.setOnBooked(this::refreshCurrent);
        addPage("dashboard", "Dashboard", new DashboardPanel(hotel));
        addPage("rooms", "Data Kamar", new RoomPanel(hotel));
        addPage("availability", "Ketersediaan Kamar", new AvailabilityPanel(hotel));
        addPage("customers", "Customer", new CustomerPanel(hotel));
        addPage("booking", "Buat Reservasi", booking);
        addPage("reservations", "Reservasi & Check-in/out", new ReservationPanel(hotel));
        addPage("payments", "Status Pembayaran", new PaymentPanel(hotel));
        addPage("navigation", "Navigasi Hotel", new GraphPanel(hotel, true));
    }

}

class CustomerDashboard extends BaseDashboard {
    public CustomerDashboard(HotelService hotel, User user) {
        super(hotel, user, "Customer");
        BookingPanel booking = new BookingPanel(hotel);
        booking.setOnBooked(this::refreshCurrent);
        RoomPanel rooms = new RoomPanel(hotel);
        rooms.setOnBook(room -> { show("booking"); booking.selectRoom(room); });
        addPage("dashboard", "Dashboard", new DashboardPanel(hotel));
        addPage("rooms", "Daftar Kamar", rooms);
        addPage("availability", "Cek Ketersediaan", new AvailabilityPanel(hotel));
        addPage("booking", "Pesan Kamar", booking);
        addPage("reservations", "Reservasi Saya", new ReservationPanel(hotel));
        addPage("payments", "Status Pembayaran", new PaymentPanel(hotel));
        addPage("navigation", "Navigasi Hotel", new GraphPanel(hotel, true));
        addPage("profile", "Profil", new ProfilePanel(hotel));
    }
}
