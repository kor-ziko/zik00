package com.zik00.admin.service.agency_management.shipping;
import com.zik00.admin.domain.agency_management.shipping.ShippingInvoice;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.admin.repository.agency_management.shipping.ShippingInvoiceRepository;
import com.zik00.admin.repository.agency_management.warehouse.*;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.repository.*;
import com.zik00.shop.service.product.pricing.DailyDisplayExchangeRateService;
import com.zik00.shop.dto.product.pricing.DisplayExchangeRatesResponse;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ShippingInvoiceServiceTest {
 final ShippingInvoiceRepository invoices=mock(ShippingInvoiceRepository.class);
 final WarehouseAdminOrderRepository orders=mock(WarehouseAdminOrderRepository.class);
 final WarehouseReceiptRepository receipts=mock(WarehouseReceiptRepository.class);
 final PurchaseFulfillmentRepository fulfillments=mock(PurchaseFulfillmentRepository.class);
 final InquiryRepository inquiries=mock(InquiryRepository.class);
 final DailyDisplayExchangeRateService exchange=mock(DailyDisplayExchangeRateService.class);
 final ShippingInvoiceService service=new ShippingInvoiceService(invoices,orders,receipts,fulfillments,inquiries,exchange);
 ShippingInvoiceService.Publish request(){return new ShippingInvoiceService.Publish(3,1000,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,"EMS",1000,3000,0,true);}
 void setup(){var order=mock(WarehouseOrder.class);when(order.getId()).thenReturn(3L);when(order.getMemberId()).thenReturn(7L);when(orders.locked(3)).thenReturn(Optional.of(order));var receipt=new WarehouseReceipt("상품","","","",1,Instant.now(),Instant.now());receipt.match(3);when(receipts.findByWarehouseOrderIdIn(List.of(3L))).thenReturn(List.of(receipt));when(exchange.ratesFor("KRW")).thenReturn(new DisplayExchangeRatesResponse("KRW",LocalDate.now(),Map.of("JPY",new BigDecimal("9.5"))));when(invoices.saveAndFlush(any())).thenAnswer(c->c.getArgument(0));}
 @Test void packingCostsUseActualFeeAndCurrentExchangeRate(){setup();var invoice=service.publish(request());assertThat(invoice.getAmountKrw()).isEqualTo(12500);assertThat(invoice.getWeightGrams()).isEqualTo(1000);assertThat(invoice.settled()).isFalse();verify(inquiries).save(any());}
 @Test void unreceivedGoodsCannotBeBilled(){setup();when(receipts.findByWarehouseOrderIdIn(any())).thenReturn(List.of());assertThatThrownBy(()->service.publish(request())).hasMessageContaining("입고품");verify(invoices,never()).saveAndFlush(any());}
 @Test void duplicateInvoiceCannotChargeAgain(){setup();when(invoices.findByWarehouseOrderId(3)).thenReturn(Optional.of(mock(ShippingInvoice.class)));assertThatThrownBy(()->service.publish(request())).hasMessageContaining("중복");verify(invoices,never()).saveAndFlush(any());}
 @Test void dispatchRequiresSettledInvoice(){assertThatThrownBy(()->service.requireSettled(3)).hasMessageContaining("결제");var invoice=mock(ShippingInvoice.class);when(invoices.findByWarehouseOrderId(3)).thenReturn(Optional.of(invoice));assertThatThrownBy(()->service.requireSettled(3)).isInstanceOf(IllegalArgumentException.class);when(invoice.settled()).thenReturn(true);assertThatCode(()->service.requireSettled(3)).doesNotThrowAnyException();}
 @Test void staleExchangeRateCannotPublishAnInvoice(){setup();when(exchange.ratesFor("KRW")).thenReturn(new DisplayExchangeRatesResponse("KRW",LocalDate.now().minusDays(5),Map.of("JPY",BigDecimal.TEN)));assertThatThrownBy(()->service.publish(request())).hasMessageContaining("환율");verify(invoices,never()).saveAndFlush(any());}
}
