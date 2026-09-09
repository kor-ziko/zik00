package com.zik00.admin.controller.agency_management.payment_history;

import com.zik00.admin.dto.agency_management.payment_history.PaymentHistoryResponse;
import com.zik00.admin.service.agency_management.payment_history.PaymentHistoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/agency-management/payment-history")
public class PaymentHistoryController {
    private final PaymentHistoryService service;

    public PaymentHistoryController(PaymentHistoryService service) {
        this.service = service;
    }

    @GetMapping
    public List<PaymentHistoryResponse> findAll() {
        return service.findAll();
    }
}
