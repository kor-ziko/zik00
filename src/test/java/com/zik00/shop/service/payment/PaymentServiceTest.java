package com.zik00.shop.service.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.zik00.shop.domain.User;
import com.zik00.shop.domain.DeliveryAddress;
import com.zik00.shop.domain.cart.CartItem;
import com.zik00.shop.dto.payment.PaymentPrepareRequest;
import com.zik00.shop.dto.payment.PaymentMethodResponse;
import com.zik00.shop.dto.product.pricing.LandedPriceEstimateResponse;
import com.zik00.shop.repository.DeliveryAddressRepository;
import com.zik00.shop.repository.PurchaseRepository;
import com.zik00.shop.repository.PurchaseFulfillmentRepository;
import com.zik00.shop.repository.cart.CartRepository;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.pricing.DailyDisplayExchangeRateService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import com.zik00.admin.domain.settings_management.common.SettingEntry;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class PaymentServiceTest {
    @Test
    void selectsPaymentWindowLanguageFromCountry() {
        assertThat(EximbayGateway.paymentLanguage("KR")).isEqualTo("KR");
        assertThat(EximbayGateway.paymentLanguage("JP")).isEqualTo("JP");
        assertThat(EximbayGateway.paymentLanguage("CA")).isEqualTo("EN");
    }

    @Test
    void preparesKoreanPaymentWithoutConvertingKrwProductPrice() {
        AuthenticatedUserService auth = mock(AuthenticatedUserService.class);
        CartRepository cart = mock(CartRepository.class);
        DeliveryAddressRepository addresses = mock(DeliveryAddressRepository.class);
        PendingPaymentStore pendingStore = mock(PendingPaymentStore.class);
        EximbayGateway gateway = mock(EximbayGateway.class);
        OperatingExchangeRateService exchange = mock(OperatingExchangeRateService.class);
        DailyDisplayExchangeRateService displayExchange = mock(DailyDisplayExchangeRateService.class);
        LandedPriceService landedPrice = mock(LandedPriceService.class);
        ProductDetailService productDetail = mock(ProductDetailService.class);
        SettingEntryRepository settings = mock(SettingEntryRepository.class);
        User user = mock(User.class);
        CartItem item = mock(CartItem.class);
        DeliveryAddress address = mock(DeliveryAddress.class);

        when(auth.getCurrentUser()).thenReturn(user);
        when(user.getMemberId()).thenReturn(7L);
        when(item.getId()).thenReturn(10L);
        when(item.getProductId()).thenReturn("product-1");
        when(item.getProductName()).thenReturn("테스트 상품");
        when(item.getUnitPrice()).thenReturn(10_000L);
        when(item.getCurrency()).thenReturn("KRW");
        when(item.getOptionData()).thenReturn("{}");
        when(item.getQuantity()).thenReturn(1);
        when(cart.findByIdInAndUserId(List.of(10L), 7L)).thenReturn(List.of(item));
        when(addresses.findUserAddress(1L, 7L)).thenReturn(java.util.Optional.of(address));
        when(address.getId()).thenReturn(1L);
        when(productDetail.findById("product-1")).thenReturn(java.util.Optional.empty());
        when(exchange.currentRate()).thenReturn(new BigDecimal("0.1"));
        when(displayExchange.convert(anyLong(), eq("KRW"), eq("KRW")))
                .thenAnswer(call -> call.getArgument(0));
        when(displayExchange.convert(anyLong(), eq("JPY"), eq("KRW")))
                .thenAnswer(call -> (long) call.getArgument(0) * 10);
        when(landedPrice.estimate(any())).thenReturn(new LandedPriceEstimateResponse(
                10_000L, "KRW", new BigDecimal("0.1"), 1_000L, 300L, 100L, 1_550L,
                "예상", null, 500, true, 500, 1_000, 100L, 200L, 150L,
                1_500L, 1_600L, "테스트", List.of()
        ));
        when(gateway.supportedPaymentMethods()).thenReturn(List.of(
                new PaymentMethodResponse("P000", "카드", ""),
                new PaymentMethodResponse("P001", "PayPal", "")
        ));
        when(settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD")).thenReturn(List.of(
                new SettingEntry("COUNTRY_PAYMENT_METHOD", "KR", "대한민국", null,
                        "{\"paymentMethods\":\"P001\"}", 1, true)
        ));

        PaymentService service = new PaymentService(
                auth, cart, addresses, mock(PurchaseRepository.class),
                mock(PurchaseFulfillmentRepository.class), mock(PaymentTransactionRepository.class),
                pendingStore, gateway, exchange, displayExchange, landedPrice, productDetail,
                3_000L, new ObjectMapper(), settings
        );

        var result = service.prepare(new PaymentPrepareRequest(List.of(10L), 1L, "KRW", "KR"));

        assertThat(result.currency()).isEqualTo("KRW");
        assertThat(result.productAmount()).isEqualTo(10_000L);
        assertThat(result.totalAmount()).isEqualTo(15_500L);
        assertThat(result.paymentMethods()).extracting(PaymentMethodResponse::code).containsExactly("P001");
        verify(pendingStore).save(argThat(payment -> "KRW".equals(payment.currency())));
    }

    @Test
    void simulatedFailureDoesNotSaveAndSuccessDoes() {
        AuthenticatedUserService auth = mock(AuthenticatedUserService.class);
        CartRepository cart = mock(CartRepository.class);
        PurchaseRepository purchases = mock(PurchaseRepository.class);
        PaymentTransactionRepository payments = mock(PaymentTransactionRepository.class);
        PendingPaymentStore pendingStore = mock(PendingPaymentStore.class);
        EximbayGateway gateway = mock(EximbayGateway.class);
        User user = mock(User.class);
        PendingPaymentStore.PendingPayment pending = new PendingPaymentStore.PendingPayment(
                "payment-test", 7L, 1L, "테스트 상품", 1000L, "JPY", "JP",
                List.of(new PendingPaymentStore.PendingItem(
                        10L, "product-1", "테스트 상품", null, "https://shop.example/item/1",
                        1000L, 1, 1000L, Map.of(), 1_000, 0L, 12_000L, "KRW"
                )), 1000L, 0L, 0L, 0L
        );

        when(gateway.testSimulationEnabled()).thenReturn(true);
        when(auth.getCurrentUser()).thenReturn(user);
        when(user.getMemberId()).thenReturn(7L);
        when(pendingStore.find("payment-test")).thenReturn(java.util.Optional.of(pending));
        when(gateway.clientResultUrl(any(), any(), any())).thenAnswer(call -> call.getArgument(1).toString());

        PaymentService service = new PaymentService(
                auth, cart, mock(DeliveryAddressRepository.class), purchases,
                mock(PurchaseFulfillmentRepository.class), payments, pendingStore, gateway,
                mock(OperatingExchangeRateService.class), mock(DailyDisplayExchangeRateService.class),
                mock(LandedPriceService.class),
                mock(ProductDetailService.class), 3000L, mock(ObjectMapper.class),
                mock(SettingEntryRepository.class)
        );

        assertThat(service.simulateResult("payment-test", false).redirectUrl()).isEqualTo("FAILED");
        verify(purchases, never()).saveAll(any());
        verify(pendingStore, never()).delete(any());

        assertThat(service.simulateResult("payment-test", true).redirectUrl()).isEqualTo("PAID");
        verify(purchases).saveAll(argThat(saved -> ((List<?>) saved).size() == 1));
        verify(payments).save(argThat(payment -> payment.getPaymentAmount() == 1000L
                && "JPY".equals(payment.getCurrency())
                && "TEST_PAID".equals(payment.getPaymentStatus())));
        verify(pendingStore).delete("payment-test");
    }
}
