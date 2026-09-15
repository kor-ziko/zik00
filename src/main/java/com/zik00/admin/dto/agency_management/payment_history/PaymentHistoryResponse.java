package com.zik00.admin.dto.agency_management.payment_history;

import java.time.LocalDate;

public record PaymentHistoryResponse(
        String orderNumber,
        long memberId,
        String memberName,
        int productCount,
        long paymentAmount,
        String currency,
        String paymentStatus,
        LocalDate paidDate
) {
}
