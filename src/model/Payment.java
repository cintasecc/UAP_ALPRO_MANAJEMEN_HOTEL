package model;

import model.Enums.*;

import java.time.LocalDateTime;

public class Payment {
    private String id;
    private String reservationId;
    private String transactionId;
    private PaymentMethod method;
    private long amount;
    private PaymentStatus status;
    private LocalDateTime paymentDate;

    public Payment(String id, String reservationId, String transactionId, PaymentMethod method,
                   long amount, PaymentStatus status, LocalDateTime paymentDate) {
        this.id = id; this.reservationId = reservationId; this.transactionId = transactionId;
        this.method = method; this.amount = amount; this.status = status; this.paymentDate = paymentDate;
    }

    public String getId() { return id; }
    public String getReservationId() { return reservationId; }
    public String getTransactionId() { return transactionId; }
    public PaymentMethod getMethod() { return method; }
    public long getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public void setStatus(PaymentStatus s) { status = s; }
    public void setPaymentDate(LocalDateTime d) { paymentDate = d; }
}
