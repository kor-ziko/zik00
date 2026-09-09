package com.zik00.shop.domain.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;

@Getter
@Entity
@Table(name = "payment_transaction")
public class PaymentTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_transaction_id")
    private Long id;

    @Column(name = "order_number", nullable = false, unique = true, length = 100)
    private String orderNumber;

    @Column(name = "user_id", nullable = false)
    private long memberId;

    @Column(name = "payment_amount", nullable = false)
    private long paymentAmount;

    @Column(nullable = false, length = 10)
    private String currency;

    @Column(name = "payment_status", nullable = false, length = 30)
    private String paymentStatus;

    @Column(name = "paid_at", nullable = false)
    private LocalDateTime paidAt;

    protected PaymentTransaction() {
    }

    public PaymentTransaction(String orderNumber, long memberId, long paymentAmount, String currency, String paymentStatus) {
        this.orderNumber = orderNumber;
        this.memberId = memberId;
        this.paymentAmount = paymentAmount;
        this.currency = currency;
        this.paymentStatus = paymentStatus;
        this.paidAt = LocalDateTime.now();
    }
}
