package model;

import model.Enums.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Reservation {
    private String id;
    private String customerId;
    private String roomId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int guestCount;
    private long totalPrice;
    private ReservationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime paymentDeadline;
    /** Catatan sistem, mis. "NO_SHOW", "CANCELLED_BY_CUSTOMER". Boleh kosong. */
    private String notes;

    public Reservation(String id, String customerId, String roomId, LocalDate checkIn, LocalDate checkOut,
                       int guestCount, long totalPrice, ReservationStatus status,
                       LocalDateTime createdAt, LocalDateTime paymentDeadline, String notes) {
        this.id = id; this.customerId = customerId; this.roomId = roomId; this.checkIn = checkIn;
        this.checkOut = checkOut; this.guestCount = guestCount; this.totalPrice = totalPrice;
        this.status = status; this.createdAt = createdAt; this.paymentDeadline = paymentDeadline;
        this.notes = notes == null ? "" : notes;
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getRoomId() { return roomId; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public int getGuestCount() { return guestCount; }
    public long getTotalPrice() { return totalPrice; }
    public ReservationStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getPaymentDeadline() { return paymentDeadline; }
    public String getNotes() { return notes; }
    public void setStatus(ReservationStatus s) { status = s; }
    public void setNotes(String n) { notes = n == null ? "" : n; }

    @Override public String toString() { return id + " [" + status + "]"; }
}
