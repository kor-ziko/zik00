package com.zik00.shop.repository.payment;

import com.zik00.shop.domain.payment.PaymentTransaction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    boolean existsByOrderNumber(String orderNumber);
    List<PaymentTransaction> findAllByOrderByPaidAtDescIdDesc();
}
