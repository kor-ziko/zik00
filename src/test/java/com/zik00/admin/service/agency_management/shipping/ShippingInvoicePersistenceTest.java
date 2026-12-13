package com.zik00.admin.service.agency_management.shipping;

import com.zik00.admin.domain.agency_management.shipping.ShippingInvoice;
import com.zik00.admin.repository.agency_management.shipping.ShippingInvoiceRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = com.zik00.shop.ShopApplication.class)
@Transactional
class ShippingInvoicePersistenceTest {
    @Autowired ShippingInvoiceRepository invoices;
    @Autowired EntityManager entityManager;

    @Test void invoiceMeasurementsAndPaymentApprovalSurviveReload() {
        var invoice = invoices.saveAndFlush(new ShippingInvoice(900000000088L, 7, 1000,
                BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN, "EMS", 1000, 3000, 0, 0, 12500));
        long id = invoice.getId();
        invoice.startPayment("shipping-integration"); invoices.flush(); entityManager.clear();
        var reloaded = invoices.locked(id).orElseThrow();
        assertThat(reloaded.getState()).isEqualTo("PAYMENT_PENDING");
        assertThat(reloaded.getAmountKrw()).isEqualTo(12500);
        reloaded.paymentResult("shipping-integration", true, false);
        invoices.flush(); entityManager.clear();
        assertThat(invoices.findById(id).orElseThrow().settled()).isTrue();
    }
}
