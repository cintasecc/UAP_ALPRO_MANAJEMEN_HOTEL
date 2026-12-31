package model;

/** Kumpulan enum kecil yang dipakai di seluruh aplikasi. */
public final class Enums {
    private Enums() {}

    public enum Role { ADMIN, RECEPTIONIST, CUSTOMER }
    public enum RoomType { STANDARD, SUPERIOR, DELUXE, SUITE }
    public enum RoomStatus { ACTIVE, MAINTENANCE }
    public enum ReservationStatus { PENDING_PAYMENT, CONFIRMED, CHECKED_IN, COMPLETED, CANCELLED, EXPIRED }
    public enum PaymentStatus { UNPAID, PROCESSING, SUCCESS, FAILED, REFUNDED }
    public enum PaymentMethod { BANK_TRANSFER, DEBIT, CASH }
}
